package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import org.apache.log4j.Logger;

import java.io.*;
import java.util.*;

public class RobustMainForAllScenarios {
    private static Logger logger = Logger.getLogger(RobustMainForAllScenarios.class);

    public static void main(String[] args) throws IOException, IloException {
        boolean flagSolve = true;
        boolean keepRunning = true;
        int maxIteration = 4;
        Map<String, String> config = null;

        int globalcount = 0;
        int count = 0;
        if (args.length > 0) {
            config = parseFile(args[0]);
        }
        Integer initialMaxHolding = Integer.parseInt(config.get("max_holdingTime"));
        Integer initialHoldingTime = Integer.parseInt(config.get("holding_interval"));
        // the count variable goes upto maxIteration -1
        config.put("max_of_max_holdingTime", new Integer((maxIteration-1)*initialMaxHolding).toString());

        System.out.println("max of max:" + Integer.parseInt(config.get("max_of_max_holdingTime")));
        while(keepRunning && globalcount < 1) {
            while (flagSolve && count < maxIteration) {
                long startall = System.currentTimeMillis();

                config.put("start_time", args[1]);
                config.put("inter_time", args[2]);
                config.put("end_time", args[3]);

                int max_holding = Integer.parseInt(config.get("max_holdingTime"));
                int intv_holding = Integer.parseInt(config.get("holding_interval"));

                int solveResult = runModel(config, max_holding, intv_holding);

                if (solveResult == 0) {
                    flagSolve = false;
                    keepRunning = false;
                } else {
                    count = count + 1;
                    Integer newMax = initialMaxHolding * count;
                    config.put("max_holdingTime", newMax.toString());
                    Integer newIntv = initialHoldingTime * count;
                    //config.put("holding_interval", newIntv.toString());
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

    public static void printItinerary(NetworkForDisruptionForAllScenarios network,
                                      OptimizationAllScenario optimizationAllScenario, BufferedWriter bw) throws IloException, IOException {
        final int f = network.number_of_flightlegs;

        double costTotal = 0.0;
        for (int ii = 0; ii < f; ii++) {
            if (network.counterMap.get(ii) == null) {
                continue;
            }
            if (Integer.parseInt(network.configMap.get("start_time")) < network.arcs.get(ii).origTimeOfOriginalArc) {
                costTotal += optimizationAllScenario.costCancel[ii] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii]);
            }


            int numCopies = network.counterMap.get(ii);
            for (int j = 0; j < numCopies; j++) {
                if (Integer.parseInt(network.configMap.get("start_time")) < network.arcs.get(ii).origTimeOfOriginalArc) {
                    costTotal += (optimizationAllScenario.costFuel[ii][j]
                            + optimizationAllScenario.costDelay[ii][j]
                            + optimizationAllScenario.costSwap[ii][j])
                            * optimizationAllScenario.cplex.getValue(optimizationAllScenario.x[ii][j]);
                }
            }
        }
        bw.write("["+ network.configMap.get("start_time") +"-"+ network.configMap.get("end_time")
                + "]," + costTotal);
        bw.write("\n");

        for(int i = 0; i < network.itineraryDetailsMap.size(); i++) {
            int originalIndex = network.itineraryDetailsMap.get(i).originalIndex;
            int originalPassengers = network.itineraryDetailsMap.get(i).numberOfPassengersInOriginalIt;
            System.out.println("itinerary " + network.itineraryNumberMapping.get(i) + " " + originalPassengers);
            bw.write("itinerary " + network.itineraryNumberMapping.get(i));
            bw.write("\n Old Path "+ originalPassengers +" \n");
            System.out.println("Old Path");
            for (int[] s : (network.itineraryDetailsMap.get(i).paths.get(originalIndex))) {
                //String[] parts = s.split("-");
                System.out.print( s[0]+"-"+s[1] + " ");
                String key = s[0] + "-" + s[1];
                String tailUsed = network.reverseLookUpForTailNumber.get(key); // which nwa this belongs to
                NWa nwa = network.tailNWaMap.get(tailUsed);
                if (nwa == null) {
                    System.out.println(tailUsed + " is null " + key);
                }
                List<TopNetworkArcContainer> containerList = nwa.getTopNetworkArcContainerList();
                TopNetworkArcContainer resultArc = null;
                for (TopNetworkArcContainer container : containerList) {
                    if (container.copyNum == s[1] && container.arc1.index == s[0]) {
                        resultArc = container;
                        break;
                    }
                }
                if (resultArc != null) {
                    bw.write(resultArc.fleetType + " , "+ tailUsed + " , " + resultArc.origin.loc + " , " + resultArc.destination.loc + " , "
                            + resultArc.arc1.orig_time + " , "
                            + resultArc.arc1.dest_time + " , "
                            + originalPassengers+ "\n");
                }
            }
            for(int j = 0; j < network.itineraryDetailsMap.get(i).paths.size()+1; j++) {
                logger.debug("w[i][j] " + i + " " + j + " "
                        + optimizationAllScenario.cplex.getValue(optimizationAllScenario.w[i][j]));
                if (optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]) > 0) {
                    bw.write("New Path \n");
                    System.out.print("\n New Path \n");
                    if (j == network.itineraryDetailsMap.get(i).paths.size()) {
                        System.out.println("hypothetical "
                                + optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j]));
                        bw.write("hypothetical,other_airline,N/A,N/A,N/A,N/A,"
                                + optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j])+ "\n");
                    } else {
                        for (int[] s : (network.itineraryDetailsMap.get(i).paths.get(j))) {
                            //String[] parts = s.split("-");
                            System.out.print(s[0] + "-" + s[1] + "-" + optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j])+ " ");
                            String key = s[0] + "-" + s[1];
                            String tailUsed = network.reverseLookUpForTailNumber.get(key); // which nwa this belongs to
                            NWa nwa = network.tailNWaMap.get(tailUsed);
                            if (nwa == null) {
                                System.out.println(tailUsed + " is null " + key);
                            }
                            List<TopNetworkArcContainer> containerList = nwa.getTopNetworkArcContainerList();
                            TopNetworkArcContainer resultArc = null;
                            for (TopNetworkArcContainer container : containerList) {
                                if (container.copyNum == s[1] && container.arc1.index == s[0]) {
                                    resultArc = container;
                                    break;
                                }
                            }
                            if (resultArc != null) {
                                bw.write(resultArc.fleetType + " , " + tailUsed + " , " + resultArc.origin.loc + " , " + resultArc.destination.loc + " , "
                                        + resultArc.arc1.orig_time
                                        + " , " + resultArc.arc1.dest_time +","
                                        + optimizationAllScenario.cplex.getValue(optimizationAllScenario.v[i][j])
                                        + "\n");
                            }
                        }
                    }
                    System.out.print("\n");
                }
            }
        }

    }


    public static int runModel(Map config, int max_holding, int intv_holding) throws IOException, IloException{
        NetworkForDisruptionForAllScenarios orgNetwork = new NetworkForDisruptionForAllScenarios(config, max_holding, intv_holding);
        orgNetwork.readTopSortedNetwork();
        System.out.println("loading now");
        orgNetwork.loadItinerary(); //calculate the itinerary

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
                    File.separator + orgNetwork.configMap.get("output_dir_name") + File.separator + "itinerary.csv");
            FileOutputStream fos = null;
            try {
                fos = new FileOutputStream(fileout);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            }
            //write sn
            BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(fos));
            try {
                printItinerary(orgNetwork, optimizationAllScenario, bw);
            } catch (IloException e) {
                e.printStackTrace();
            }
            optimizationAllScenario.cplex.end();
            bw.flush();
            bw.close();
        }

        return solveResult;
    }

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