package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import org.apache.log4j.Logger;

import java.io.*;
import java.util.*;

/**
 * The main class to build and run the model
 */
public class RobustMainForAllScenarios {
    //The logger to log messages
    private static Logger logger = Logger.getLogger(RobustMainForAllScenarios.class);

    public static void main(String[] args) throws IOException, IloException {
        boolean flagSolve = true; // flag to tell to solve or stop. true then solve, false then stop
        boolean keepRunning = true; // flag to tell to keep running or stop, true run, false stop
        int maxIteration = 2; // The number of times the inner loop runs
        Map<String, String> config = null; // the config map

        int globalcount = 0; //how many times should we run the outerloop
        int count = 0;
        if (args.length > 0) { //parse the config file
            config = parseFile(args[0]);
        }
        Integer initialMaxHolding = Integer.parseInt(config.get("max_holdingTime")); // the initial max holding
        Integer initialHoldingTime = Integer.parseInt(config.get("holding_interval")); // the interval
        // the count variable goes upto maxIteration -1
        // this is the maximum holding window we will have
        config.put("max_of_max_holdingTime", new Integer((maxIteration-1)*initialMaxHolding).toString());

        System.out.println("max of max:" + Integer.parseInt(config.get("max_of_max_holdingTime")));
        //The logic is simple. Two loops. The outerloop runs twice atmost. For the first time the inner loop tries to 
        // solve the cplex model by increasing the max holding window. If it reaches the max_of_max_holdingTime without
        //finding the feasible solution, the outerloop runs the second time by removing the 
        // infeasible arc (c.f. removeTail). This logic can be removed depending on the model .
        // The outerloop never runs for the second time for passenger model as we always find the feasible solution in 
        // the first run. The outerloop twice was only used when coding for SDRFP initially
        while(keepRunning && globalcount < 1) {
            while (flagSolve && count < maxIteration) {
                long startall = System.currentTimeMillis();
                // parse the values from command line and put those in the config map
                config.put("start_time", args[1]); 
                config.put("inter_time", args[2]);
                config.put("end_time", args[3]);
                if (args.length == 6) {
                    config.put("max_holdingTime", args[4]);
                    config.put("useStart", args[5]); // add true or false
                } else {
                    System.out.println("No value for use start setting to false");
                    config.put("useStart", "false");
                }

                int max_holding = Integer.parseInt(config.get("max_holdingTime"));
                int intv_holding = Integer.parseInt(config.get("holding_interval"));

                if (!config.get("useStart").equals("true")) {
                    config.put("do_twisting", "false");
                    //intv_holding = 40;
                }

                int solveResult = runModel(config, max_holding, intv_holding); //solve the model

                if (solveResult == 0) { //if solved exit
                    flagSolve = false;
                    keepRunning = false;
                } else { //unsolved try again by increasing max holding
                    count = count + 1;
                    Integer newMax = initialMaxHolding * count;
                    config.put("max_holdingTime", newMax.toString());
                }

                long endall = System.currentTimeMillis();
                logger.info("Total time for running the program : " + (endall - startall) / (1000) + " secs");

            }
            count = 0;
            config.put("max_holdingTime", initialHoldingTime.toString());
            config.put("removeTail", "true");
            globalcount++;
        }
    }

    /**
     * This function writes out the realized itinerary and the itinerary state input for next round.
     * @param network the current network
     * @param optimizationAllScenario the optimization object that contains the result
     * @param bwRealized the outfile handler for realized iti
     * @param bwNextRound the outfile handler for next round state
     * @throws IloException
     * @throws IOException
     */

    public static void printItinerary(NetworkForDisruptionForAllScenarios network,
                                      OptimizationAllScenario optimizationAllScenario,
                                      BufferedWriter bwRealized,
                                      BufferedWriter bwNextRound) throws IloException, IOException {
        final int f = network.number_of_flightlegs; // total number of flights

        int totalReaccomodationCost = 0; //The total reaccommodated cost in network
        int totalReaccomodatedPassengers = 0; // the total number of passengers reaccomodated in network
        int totalReaccomodationDelay = 0; // The total delay of reaccommodated passengers in network
        double costTotal = 0.0; // The total airline cost for current
        double costTotalSwap = 0.0; // The total airline swap cost for current
        double costTotalDelay = 0.0; // The total airline delay cost for current
        double costTotalCancel = 0.0; // Total cancellation cost
        int reacIt = 0; // Number of reaccommodated IT
        int reacItOnOrignalShiftedFlights = 0; // IT reaccommodated on shifted
        int reacItPassengersOnOrignalShiftedFlights = 0; // passengers reaccommodated on shifted
        int reacItPassengerDelayOnOrignalShiftedFlights = 0; // total delay (reacItDelayOnOrignalShiftedFlights * num_passenger) of reaccomodated on shifted flights
        int reacItDelayOnOrignalShiftedFlights = 0; // total aircraft delay for reaccommodated passengers on shifted

        int reacItOnOrignalFlightsDelayed = 0; // ITs on original with delay
        int reacItOnOrignalFlightsNotDelayed = 0; // ITs not delayed
        int reacItPassengersOnOrignalFlightsDelayed = 0; // passengers delayed on original
        int reacItPassengersOnOrignalFlightsNotDelayed = 0; // passengers on time
        int reacItPassengerDelayOnOrignalFlights = 0; // total passenger delay on original IT
        int reacItDelayOnOrignalFlights = 0; // total delay on original IT

        int reacItOnOtherFlights = 0; // IT taking another tailNum  in network
        int reacItPassengersOnOtherFlights = 0; // Passengers moving out of network
        int reacItDelayOnOtherFlights = 0; // total delay for IT
        int reacItPassengersDelayOnOtherFlights = 0; // total delay for passengers
        int reaccomodationCostOutside = 0; // the reaccomodation cost for outside network
        int outsideAirlinesIt = 0; // IT on outside network
        int outsideAirlinesItPass = 0; // passengers on outside network

        // Below we just compute the total airlines cost of current and lookahead
        for (int ii = 0; ii < f; ii++) {
            if (network.counterMap.get(ii) == null) {
                continue;
            }
            if (Integer.parseInt(network.configMap.get("start_time")) < network.arcs.get(ii).origTimeOfOriginalArc
                    && (network.arcs.get(ii).origTimeOfOriginalArc <= Integer.parseInt(network.configMap.get("inter_time")))) {
                costTotal += optimizationAllScenario.costCancel[ii] *
                        Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii]));
                costTotalCancel += optimizationAllScenario.costCancel[ii] *
                        Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii]));
            }


            int numCopies = network.counterMap.get(ii);
            for (int j = 0; j < numCopies; j++) {
                if (Integer.parseInt(network.configMap.get("start_time")) < network.arcs.get(ii).origTimeOfOriginalArc
                        && (network.arcs.get(ii).origTimeOfOriginalArc <= Integer.parseInt(network.configMap.get("inter_time")))) {
                    costTotal += (optimizationAllScenario.costFuel[ii][j]
                            + optimizationAllScenario.costDelay[ii][j]
                            + optimizationAllScenario.costSwap[ii][j])
                            * Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.x[ii][j]));
                    costTotalDelay += (optimizationAllScenario.costDelay[ii][j])
                            * Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.x[ii][j]));
                    costTotalSwap += (optimizationAllScenario.costSwap[ii][j])
                            * Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.x[ii][j]));
                }
            }
        }
        bwRealized.write("["+ network.configMap.get("start_time") +"-"+ network.configMap.get("inter_time")
                + "]totalCost " + costTotal + " delayCost " + costTotalDelay + " swapCost "
                + costTotalSwap + " cancellationCost " + costTotalCancel);
        bwRealized.write("\n");

        //End of calculation of total cost for airlines current and lookahead


        // For the itineraries that were not considered (see itineraryToBeSkipped definition)
        // we just write them out as they are
        for (String value: network.itineraryToBeSkipped.values()) {
            //write the line as it is for all itinerary not considered
            bwNextRound.write("\n");
            bwNextRound.write(value);
        }

        // Open the v_ij file for writing which is used as initial solution input later

        File fileOut = new File(network.configMap.get("input_dir")
                + "vij_"
                + Integer.parseInt(network.configMap.get("start_time")) + ".csv");
        FileOutputStream fos = null;
        BufferedWriter bfos = null;
        try {
            fos = new FileOutputStream(fileOut);
            bfos = new BufferedWriter(new OutputStreamWriter(fos));
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        // Now the main loop to go over all the itineraries that we considered
        for(int i = 0; i < network.itineraryDetailsMap.size(); i++) {
            // if there is nothing to be realized continue
            if (network.itineraryToBeRealizedCount.get(network.itineraryNumberMapping.get(i)) == null) {
                continue;
            }
            int originalIndex = network.itineraryDetailsMap.get(i).originalIndex;
            int originalPassengers = network.itineraryDetailsMap.get(i).numberOfPassengersInOriginalIt;
            System.out.println(network.itineraryDetailsMap.get(i).orgNumInFile);
            bfos.write(network.itineraryDetailsMap.get(i).orgNumInFile + ","+optimizationAllScenario.cplex.getValue(
                    optimizationAllScenario.v[i][network.itineraryDetailsMap.get(i).originalIndex]));
            bfos.write("\n");
            System.out.println("itinerary " + network.itineraryNumberMapping.get(i) + " " + originalPassengers);
            bwRealized.write("itinerary " + network.itineraryNumberMapping.get(i));
            bwRealized.write("\n Old Path "+ originalPassengers +" \n");
            System.out.println("Old Path");
            String oldPathStringRealized = "";
            //Printing the old path here
            for (int[] s : (network.itineraryDetailsMap.get(i).paths.get(originalIndex))) {
                //String[] parts = s.split("-");
                TopNetworkArc resultArcOrg = null;
                for (TopNetworkArc arc : network.arcs) {
                    if (arc.isOriginal && arc.index == s[0]) {
                        resultArcOrg = arc;
                        break;
                    }
                }
                // if we found the result arc
                if (resultArcOrg != null) {
                    // we add +1 as originalArcNumber is one less when we read in to start from 0
                    System.out.print(s[0] + "-" + s[1] + " orgArc " + (resultArcOrg.originalArcNumber + 1) + ", ");
                    oldPathStringRealized += s[0];
                    bwRealized.write(resultArcOrg.airType + " , " + resultArcOrg.tailNum + " , " + resultArcOrg.orig_ASQP + " , " + resultArcOrg.dest_ASQP + " , "
                            + resultArcOrg.orig_time + " , "
                            + resultArcOrg.dest_time + " , "
                            + originalPassengers + "\n");
                } else { // we didn't find it so it must be in the past (-1) or no feasible path exists (-100)
                    System.out.print(s[0] + "-" + s[1] + " orgArc -100 , ");
                    oldPathStringRealized += s[0];
                    bwRealized.write( s[0] + "-" + s[1] + " orgArc -100 , "
                            + originalPassengers + "\n");
                }
            }
            //Now we print the new realized path strings
            String newPathStringRealizedAllPaths = "";
            List<TopNetworkArcContainer> realizedArcs = new ArrayList<>(); //list of realized arcs
            List<TopNetworkArcContainer> unrealizedArcs = new ArrayList<>(); // list of arcs that can't be realized
            for(int j = 0; j < network.itineraryDetailsMap.get(i).paths.size()+1; j++) {
                String newPathStringRealized = "";
                if (Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j])) > 0) {
                    // Generate unique pID
                    String pID;
                    if (network.itineraryNumberMapping.get(i) < 1000000) {
                        pID = new Integer(1000000 * j + network.itineraryNumberMapping.get(i)).toString(); //create new itinerary
                    } else {
                        pID = new Integer(new Random().nextInt() & Integer.MAX_VALUE).toString(); // if it is an already created one then create
                        // one which is random
                    }
                    Integer numPassengers = (int)Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]));
                    bwRealized.write("New Path \n");
                    System.out.print("\n New Path \n");
                    if (j == network.itineraryDetailsMap.get(i).paths.size()) { // if this is the last index then its hypothetical
                        newPathStringRealized += "other";
                        outsideAirlinesIt++;
                        outsideAirlinesItPass += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]));
                        System.out.println("hypothetical "
                                + optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]));
                        bwRealized.write("hypothetical,other_airline,N/A,N/A,N/A,N/A,"
                                + optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j])+ "\n");
                        reaccomodationCostOutside+= Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]))
                                * optimizationAllScenario.costReaccommodation[i][j];
                    } else { // it is not the last so we must have some arcs assigned to it. We find that path
                        TopNetworkArcContainer resultArcNew = null;
                        boolean alreadyCounted = false;
                        for (int[] s : (network.itineraryDetailsMap.get(i).paths.get(j))) {
                            //String[] parts = s.split("-");
                            int arcUsed = s[0];
                            int numCopies = network.counterMap.get(arcUsed);
                            int copyUsed = 0;
                            for (int cp = 0; cp < numCopies; cp++) {
                                if (Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.x[arcUsed][cp])) == 1) {
                                    copyUsed = cp;
                                    break;
                                }

                            }
                            String key = arcUsed + "-" + copyUsed;
                            String tailUsed = network.reverseLookUpForTailNumber.get(key); // which nwa this belongs to
                            NWa nwa = network.tailNWaMap.get(tailUsed);
                            if (nwa == null) {
                                System.out.println(tailUsed + " is null " + key);
                            }
                            List<TopNetworkArcContainer> containerList = nwa.getTopNetworkArcContainerList();
                            boolean considered = false;
                            for (TopNetworkArcContainer container : containerList) {
                                if (container.copyNum == copyUsed && container.arc1.index == arcUsed) {
                                    System.out.print(s[0] + "-" + s[1] +" Org " + (container.arc1.originalArcNumber +1)+ "-" + optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j])+ " ");
                                    newPathStringRealized += arcUsed;
                                    resultArcNew = container;
                                    if (container.arc1.origTimeOfOriginalArc <= Integer.parseInt(network.configMap.get("inter_time"))) {
                                        considered = true;
                                        realizedArcs.add(container);
                                        if (!alreadyCounted && (network.itineraryDetailsMap.get(i).originalIndex != j)) {
                                            totalReaccomodationCost += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]))
                                                    * optimizationAllScenario.costReaccommodation[i][j];
                                            totalReaccomodatedPassengers += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]));
                                            totalReaccomodationDelay += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]))
                                                    * optimizationAllScenario.passengerDelays[i][j];
                                            alreadyCounted = true;
                                        }
                                    } else {
                                        unrealizedArcs.add(container);
                                    }
                                    break;
                                }
                            }
                            if (considered) {
                                bwRealized.write(resultArcNew.fleetType + " , " + tailUsed + " , " + resultArcNew.origin.loc + " , " + resultArcNew.destination.loc + " , "
                                        + resultArcNew.arc1.orig_time
                                        + " , " + resultArcNew.arc1.dest_time +" , "
                                        + optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j])
                                        + "\n");
                            }  else {
                                bwRealized.write(resultArcNew.fleetType + " , " + tailUsed + " , " + resultArcNew.origin.loc + " , " + resultArcNew.destination.loc + " , "
                                        + resultArcNew.arc1.orig_time
                                        + " , " + resultArcNew.arc1.dest_time +" , "
                                        + optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j])
                                        + " not considered\n");
                            }

                        }
                        // we break the itinerary and write the leg that is left here if only one is realized

                        if (network.itineraryToBeRealizedCount.get(network.itineraryNumberMapping.get(i)) == 1
                                && network.itineraryToBeSolvedCount.get(network.itineraryNumberMapping.get(i)) == 1 ) {
                            if (unrealizedArcs.size() == 0) {
                                //The itineary is realized and it is within the roll window so we write the remaining one
                                //if there is one
                                String line = network.itineraryToBeSolved.get(network.itineraryNumberMapping.get(i));
                                String splitValues[] = line.trim().split("\\s*,\\s*");
                                pID = splitValues[0];
                                String destT = splitValues[4];
                                String arc2Str = splitValues[7]; // If its missing it is "na"
                                String DELIMITER = ",";
                                //set the value to the second arc if there is a second arc
                                if (!arc2Str.equals("na")) {
                                    String dest = splitValues[8];
                                    String toBeWritten = pID + DELIMITER + resultArcNew.arc1.dest_ASQP + DELIMITER
                                            +resultArcNew.arc1.dest_time + DELIMITER + dest
                                            + DELIMITER + destT + DELIMITER + numPassengers + DELIMITER
                                            + arc2Str + DELIMITER + "na";
                                    bwNextRound.write("\n");
                                    bwNextRound.write(toBeWritten);
                                }
                            } else if (unrealizedArcs.size() == 1 && realizedArcs.size() == 0) {
                                // Write the itinerary as it is
                                // The case when we solve but the itinenary which should have been realized is not realized
                                // as the chosen itinenary arcs original time fall outside the current inter_time
                                TopNetworkArcContainer unrealizedArc = unrealizedArcs.get(0);
                                String DELIMITER = ",";
                                String line = network.itineraryToBeSolved.get(network.itineraryNumberMapping.get(i));
                                String splitValues[] = line.trim().split("\\s*,\\s*");
                                String src = splitValues[1];
                                String srcT = splitValues[2];
                                String dst = splitValues[3];
                                String destT = splitValues[4];
                                String arc1Str = splitValues[6];
                                String arc2Str = splitValues[7]; // If its missing it is "na"
                                String toBeWritten = pID + DELIMITER + src + DELIMITER
                                        + srcT + DELIMITER + dst
                                        + DELIMITER + destT + DELIMITER + numPassengers + DELIMITER
                                        + arc1Str + DELIMITER + arc2Str;
                                bwNextRound.write("\n");
                                bwNextRound.write(toBeWritten);
                            } else if (unrealizedArcs.size() == 1 && realizedArcs.size() == 1) {
                                // case where one itinerary is split into two and one of them
                                //can be realized but the other one cannot be realized
                                // we should write the unrealized and the second arc if present
                                String line = network.itineraryToBeSolved.get(network.itineraryNumberMapping.get(i));
                                String splitValues[] = line.trim().split("\\s*,\\s*");
                                String destT = splitValues[4];
                                String arc2Str = splitValues[7]; // If its missing it is "na"
                                String DELIMITER = ",";
                                //set the value to the second arc if there is a second arc
                                TopNetworkArcContainer unrealizedArc = unrealizedArcs.get(0);
                                if (!arc2Str.equals("na")) {
                                    String dest = splitValues[8];
                                    String toBeWritten = pID + DELIMITER + unrealizedArc.arc1.orig_ASQP + DELIMITER
                                            + unrealizedArc.arc1.orig_time + DELIMITER + dest
                                            + DELIMITER + destT + DELIMITER + numPassengers + DELIMITER
                                            + (unrealizedArc.arc1.originalArcNumber+1) + DELIMITER + arc2Str + DELIMITER
                                            + unrealizedArc.arc1.dest_ASQP;
                                    bwNextRound.write("\n");
                                    bwNextRound.write(toBeWritten);
                                } else { // The second arc is not present
                                    String toBeWritten = pID + DELIMITER + unrealizedArc.arc1.orig_ASQP + DELIMITER
                                            + unrealizedArc.arc1.orig_time + DELIMITER + unrealizedArc.arc1.dest_ASQP
                                            + DELIMITER + destT + DELIMITER + numPassengers + DELIMITER
                                            + (unrealizedArc.arc1.originalArcNumber+1) + DELIMITER + arc2Str;
                                    bwNextRound.write("\n");
                                    bwNextRound.write(toBeWritten);
                                }

                            }
                        } else if (network.itineraryToBeRealizedCount.get(network.itineraryNumberMapping.get(i)) >= 1
                                && network.itineraryToBeSolvedCount.get(network.itineraryNumberMapping.get(i)) == 2) {
                            if (realizedArcs.size() == 0) {
                                //The case when we solve both but none is realized
                                String line = network.itineraryToBeSolved.get(network.itineraryNumberMapping.get(i));
                                String splitValues[] = line.trim().split("\\s*,\\s*");
                                String src = splitValues[1];
                                String srcT = splitValues[2];
                                String dst = splitValues[3];
                                String destT = splitValues[4];
                                String arc1Str = splitValues[6];
                                String arc2Str = splitValues[7]; // If its missing it is "na"
                                String DELIMITER = ",";
                                String toBeWritten = pID + DELIMITER + src + DELIMITER + srcT + DELIMITER
                                        + dst + DELIMITER + destT + DELIMITER + numPassengers + DELIMITER
                                        + arc1Str + DELIMITER + arc2Str;

                                bwNextRound.write("\n");
                                //bwNextRound.write(toBeWritten);
                                bwNextRound.write(line); //write the whole line.. no need to write the new pid
                            } else if (realizedArcs.size() == 1 && unrealizedArcs.size() == 0) {
                                //nothing to do as two arc itinerary is replaced by one and solved
                            } else if (realizedArcs.size() == 1 && unrealizedArcs.size() == 1) { //one is realized and one not
                                String DELIMITER = ",";
                                //set the value to the second arc if there is a second arc
                                TopNetworkArcContainer unrealizedArc = unrealizedArcs.get(0);
                                String toBeWritten = pID + DELIMITER + unrealizedArc.arc1.orig_ASQP + DELIMITER
                                        + unrealizedArc.arc1.orig_time + DELIMITER + unrealizedArc.arc1.dest_ASQP
                                        + DELIMITER + unrealizedArc.arc1.dest_time + DELIMITER + numPassengers + DELIMITER
                                        + (unrealizedArc.arc1.originalArcNumber+1) + DELIMITER + "na";
                                bwNextRound.write("\n");
                                bwNextRound.write(toBeWritten);
                            }
                        }
                    }
                    System.out.print("\n");
                    newPathStringRealizedAllPaths+=newPathStringRealized;
                    if (realizedArcs.size() != 0 && !newPathStringRealized.equals("")
                            && (!newPathStringRealized.equals(oldPathStringRealized)
                            ||  network.itineraryDetailsMap.get(i).inPast)
                            && !newPathStringRealized.contains("other")) {
                        //not the shifted arc as original
                        reacItOnOtherFlights++;
                        reacItPassengersOnOtherFlights += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]));
                        reacItPassengersDelayOnOtherFlights += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]))
                                * optimizationAllScenario.passengerDelays[i][j];
                        reacItDelayOnOtherFlights += optimizationAllScenario.passengerDelays[i][j];
                    } else if (realizedArcs.size() != 0 &&
                            !newPathStringRealized.equals("") && !newPathStringRealized.contains("other")) { // must be shifted arcs as original
                        if (network.itineraryDetailsMap.get(i).originalIndex != j) {
                            //if this is not the original itnearary
                            reacItOnOrignalShiftedFlights++;
                            reacItPassengersOnOrignalShiftedFlights += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]));
                            reacItPassengerDelayOnOrignalShiftedFlights += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]))
                                    * optimizationAllScenario.passengerDelays[i][j];
                            reacItDelayOnOrignalShiftedFlights += optimizationAllScenario.passengerDelays[i][j];
                        } else {
                            // original delays
                            if (optimizationAllScenario.passengerDelays[i][j] > 0) {
                                reacItOnOrignalFlightsDelayed++;
                                reacItPassengersOnOrignalFlightsDelayed += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]));
                                reacItPassengerDelayOnOrignalFlights += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]))
                                        * optimizationAllScenario.passengerDelays[i][j];
                                reacItDelayOnOrignalFlights += optimizationAllScenario.passengerDelays[i][j];
                            } else {
                                reacItOnOrignalFlightsNotDelayed++;
                                reacItPassengersOnOrignalFlightsNotDelayed += Math.round(optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]));
                            }
                        }
                    }
                }
            }
            if (realizedArcs.size() != 0 && !newPathStringRealizedAllPaths.equals("")
                    && (!newPathStringRealizedAllPaths.equals(oldPathStringRealized)
                    || network.itineraryDetailsMap.get(i).inPast)) {
                System.out.println("Doesn't match " + oldPathStringRealized + " " + newPathStringRealizedAllPaths);
                reacIt++;
            }
        }
        bwRealized.write("total_itinerary_reac_in_network,"+ reacIt
                + ",total_reacco_cost_in_network," + totalReaccomodationCost
                + ",total_passenger_delay_in_network," + totalReaccomodationDelay
                + ",total_passengers_moved_in_network (either shifed or other flight)," + totalReaccomodatedPassengers
                + ",num_it_on_shifted," + reacItOnOrignalShiftedFlights
                + ",it_delay_on_shifted," + reacItDelayOnOrignalShiftedFlights
                + ",num_passengers_on_shifted," + reacItPassengersOnOrignalShiftedFlights
                + ",total_pass_delay_on_shifted," + reacItPassengerDelayOnOrignalShiftedFlights
                + ",num_it_on_org," + reacItOnOrignalFlightsDelayed // these are delayed ones
                + ",it_delay_on_org," + reacItDelayOnOrignalFlights
                + ",num_passengers_on_org," + reacItPassengersOnOrignalFlightsDelayed
                + ",total_pass_delay_on_org," + reacItPassengerDelayOnOrignalFlights
                + ",num_it_on_other_flight," + reacItOnOtherFlights
                + ",it_delay_on_other_flight," + reacItDelayOnOtherFlights
                + ",num_passengers_on_other_flight," + reacItPassengersOnOtherFlights
                + ",total_pass_delay_on_other_flight," + reacItPassengersDelayOnOtherFlights
                + ",itinerary_that_took_outside_airline," + outsideAirlinesIt
                + ",passengers_that_took_outside_airline," + outsideAirlinesItPass
                + ",total_reacco_cost_outside_airline," + reaccomodationCostOutside
                + ",num_it_on_org_no_delay," + reacItOnOrignalFlightsNotDelayed // these are not delayed
                + ",num_passengers_on_org_no_delay," + reacItPassengersOnOrignalFlightsNotDelayed + "\n");
        bfos.flush();
        bfos.close();
    }


    public static int runModel(Map config, int max_holding, int intv_holding) throws IOException, IloException{
        NetworkForDisruptionForAllScenarios orgNetwork = new NetworkForDisruptionForAllScenarios(config, max_holding, intv_holding);
        orgNetwork.readTopSortedNetwork();
        System.out.println("loading now");
        if (orgNetwork.passengerFlag) {
            orgNetwork.loadItinerary(Integer.parseInt(orgNetwork.configMap.get("start_time")),
                    Integer.parseInt(orgNetwork.configMap.get("inter_time"))); //calculate the itinerary
        }

        int numOfConnectionArcs0 = orgNetwork.getTotalNumConnArcs();
        logger.info("numConnArcsRobust0=" + numOfConnectionArcs0);

        OptimizationAllScenario optimizationAllScenario = new OptimizationAllScenario(config,
                orgNetwork);
        optimizationAllScenario.addObjCon(config, orgNetwork);
        int solveResult = 0;
        try {
            solveResult = optimizationAllScenario.solveModel(config, orgNetwork);
        } catch (IloException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }


        if (solveResult == 0) {//printing results
            File fileout = new File("allFleet" +
                    File.separator + orgNetwork.configMap.get("output_dir_name") +
                    File.separator + "itinerary_realized_" + orgNetwork.configMap.get("inter_time") + ".csv");
            FileOutputStream fos = null;
            FileOutputStream fosNextRound = null;
            File fileOutForNextRound = new File(orgNetwork.configMap.get("input_dir")
                    + orgNetwork.configMap.get("itinerary_file") + "_"
                    + Integer.parseInt(orgNetwork.configMap.get("inter_time")) + ".csv");
            try {
                fos = new FileOutputStream(fileout);
                fosNextRound = new FileOutputStream(fileOutForNextRound);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            }
            //write itinenary
            if (orgNetwork.passengerFlag) {
                BufferedWriter bwRealized = new BufferedWriter(new OutputStreamWriter(fos));
                BufferedWriter bwForNextRound = new BufferedWriter(new OutputStreamWriter(fosNextRound));
                bwForNextRound.write(orgNetwork.passengerHeader);
                try {
                    printItinerary(orgNetwork, optimizationAllScenario, bwRealized, bwForNextRound);
                } catch (IloException e) {
                    e.printStackTrace();
                }
                optimizationAllScenario.cplex.end();
                bwRealized.flush();
                bwRealized.close();
                bwForNextRound.flush();
                bwForNextRound.close();
            }
        }

        return solveResult;
    }

    /**
     * Function to parse the config file, reads the input to create a map of config
     * @param fileLocation the file location
     * @return
     */
    public static Map<String, String> parseFile(String fileLocation) {
        Map < String, String > mapOfConfig = new HashMap<String, String>();
        FileReader fp = null; //local
        try {
            fp = new FileReader(fileLocation);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        //read line by line
        //split by =
        //put key value and return

        BufferedReader br = new BufferedReader(fp);

        try
        {
            String line1;// = br1.readLine();
            while ((line1  = br.readLine() )   != null) {
                String[] temp = line1.trim().split("\\s*=\\s*");
                String mcKey = temp[0];
                String mcValue = temp[1];

                mapOfConfig.put(mcKey, mcValue);
            }

        } catch (IOException e) {
            System.out.println("File opening error " + e);
        }

        return mapOfConfig;
    }

}
