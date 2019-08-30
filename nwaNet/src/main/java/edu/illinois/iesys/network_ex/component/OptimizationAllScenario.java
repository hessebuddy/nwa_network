package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import ilog.concert.IloLinearNumExpr;
import ilog.concert.IloNumVar;
import ilog.concert.IloSOS1;
import ilog.cplex.IloCplex;
import org.apache.log4j.Logger;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class OptimizationAllScenario {

    static double EPS = 1.0e-4;

    public static class SOSbranch extends IloCplex.BranchCallback {
        IloSOS1[] _sos;

        public SOSbranch(IloSOS1[] sos) {
            _sos = sos;
        }

        public void main() throws IloException {
            double bestx = EPS;
            int    besti = -1;
            int    bestj = -1;
            int    num   = _sos.length;

            IloNumVar[] var = null;
            double[]    x   = null;

            for (int i = 0; i < num; ++i) {
                if ( getSOSFeasibility(_sos[i])
                        .equals(IloCplex.IntegerFeasibilityStatus.Infeasible) ) {
                    var = _sos[i].getNumVars();
                    x = getValues(var);

                    int n = var.length;
                    for (int j = 0; j < n; ++j) {
                        double inf = Math.abs(x[j] - Math.round(x[j]));
                        if ( inf > bestx ) {
                            bestx = inf;
                            besti = i;
                            bestj = j;
                        }
                    }
                }
            }

            if ( besti >= 0 ) {
                var = _sos[besti].getNumVars();
                int n = var.length;

                IloCplex.BranchDirection[] dir = new IloCplex.BranchDirection[n];
                double[]                   val = new double[n];

                for (int j = 0; j < n; ++j) {
                    if ( j != bestj ) {
                        dir[j] = IloCplex.BranchDirection.Down;
                        val[j] = 0.0;
                    } else {
                        dir[j] = IloCplex.BranchDirection.Up;
                        val[j] = 1.0;
                    }
                }
                makeBranch(var, val, dir, getObjValue());
                makeBranch(var[bestj], 0.0,
                        IloCplex.BranchDirection.Down, getObjValue());
            }
        }
    }


    private static Logger logger = Logger.getLogger(OptimizationAllScenario.class);
    public IloCplex cplex;
    public IloLinearNumExpr objectiveFunction;


    double[][] costFuel;
    int[][] costDelay;
    int[][] costSwap;
    int[] costCancel;
    double[][] costReaccommodation;
    int[][] passengerDelays;
    final int maxOriginalItinerary;
    Map<Integer, ItineraryDetails> itineraryDetailsMap; //itineraryDetailsMap that contains passeger Num
    IloNumVar[] y;
    IloNumVar[][] x;
    IloNumVar[] z;
    IloNumVar[][] v;
    IloNumVar[][] w;

    int delayParameter = 10;
    int swapParameter = 500;
    int SWAP_COST_INTER_FLEET = 1000;
    int recommodationParameterOtherAirline = 20318; //cancellation
    public static int FIXED_REACCO_COST = 400;
    
    Map<Integer, IloNumVar> mapOfBoolVar;


    /**
     *
     * @param inputNetwork The current network
     * @param p the p in pi_pr i.e. the passenger itinerary number
     * @param r the alternate itinerary
     * @return
     */
    public double getReaccomodationConst(NetworkForDisruptionForAllScenarios inputNetwork, int p, int r ){
        Map<Integer, ItineraryDetails> itineraryDetailsMap = inputNetwork.itineraryDetailsMap;
        List<List<int[]>> paths = itineraryDetailsMap.get(p).paths; //list of itineraries
        List<int[]> itinerary = paths.get(r);
        double re_accomo_parameter;
        // itinerary example: {[10,1], [11,200]}
        if (itinerary.size() == 2 && (itinerary.get(0)[0] == itineraryDetailsMap.get(p).firstArc)
                && (itinerary.get(1)[0] == itineraryDetailsMap.get(p).secondArc)) {
            return 1.09*itineraryDetailsMap.get(p).pathDelays.get(r)/60;
        } else if (itinerary.size() == 1 && itinerary.get(0)[0] == itineraryDetailsMap.get(p).firstArc ) {
            return 1.09*itineraryDetailsMap.get(p).pathDelays.get(r)/60 ;
        } else if (itineraryDetailsMap.get(p).firstArc == -1) { //itinerary where the first arc is in the past
            return FIXED_REACCO_COST + 1.09*itineraryDetailsMap.get(p).pathDelays.get(r)/60;
        } else {
            re_accomo_parameter = FIXED_REACCO_COST + 1.09* itineraryDetailsMap.get(p).pathDelays.get(r)/60;
        }
        return re_accomo_parameter;
    }

    /**
     * Get the capacity for this flight
     * @param inputNetwork
     * @param i
     * @param j
     * @return
     */
    public int getCapacity(NetworkForDisruptionForAllScenarios inputNetwork, int i, int j ) {
        int capacity = 800;
        String key = i + "-" + j;
        String tailUsed = inputNetwork.reverseLookUpForTailNumber.get(key); // which nwa this belongs to
        NWa nwa = inputNetwork.tailNWaMap.get(tailUsed);
        if (nwa == null) {
            System.out.println(tailUsed + " is null " + key);
        }
        List<TopNetworkArcContainer> containerList = nwa.getTopNetworkArcContainerList();
        for (TopNetworkArcContainer container : containerList) {
            if (container.copyNum == j && container.arc1.index == i) {
                return container.capacity;
            }
        }
        //System.out.println("returning capacity " + capacity + " " + tailUsed + depAirport + departureTime);
        return capacity;
    }


    public OptimizationAllScenario(Map<String, String> configMap,
                                   NetworkForDisruptionForAllScenarios currentNetwork) throws IloException, IOException{
        int numberOfConnectionArcs = currentNetwork.getTotalNumConnArcs();

        maxOriginalItinerary = currentNetwork.itineraryDetailsMap.size();
        final int k = currentNetwork.maxCopyNum; //# of flight copies
        final int f = currentNetwork.number_of_flightlegs; //# of flight legs
        itineraryDetailsMap = currentNetwork.itineraryDetailsMap; //itineraryDetailsMap that contains passeger Num


        System.out.println("number_of_flightlegs_considered f = " + f + " max_copies k = " + k);

        Map<String, NWa> tailNWaMap = currentNetwork.tailNWaMap;

        costFuel = new double[f][];
        costDelay = new int[f][];
        costSwap = new int[f][];
        costCancel = new int[f];
        mapOfBoolVar = new HashMap<>();
        costReaccommodation = new double[maxOriginalItinerary][];
        passengerDelays = new int[maxOriginalItinerary][];
        cplex = new IloCplex();
        objectiveFunction = cplex.linearNumExpr();
        cplex.setParam(IloCplex.IntParam.RepairTries, 1000);
        cplex.setParam(IloCplex.IntParam.MIPDisplay, 5);
        //cplex.setParam(IloCplex.Param.MIP.Display, 4); //Decides what CPLEX reports to the screen
        //cplex.setParam(IloCplex.Param.TimeLimit, 600); //  seconds
        //cplex.setParam(IloCplex.IntParam.NodeAlg,IloCplex.Algorithm.Dual);
        cplex.setParam(IloCplex.IntParam.DPriInd, 2);
        cplex.setParam(IloCplex.BooleanParam.PerInd, true);
        /* IloCplex.Param.RootAlgorithm : 0 let CPLEX choose; default, 1   Primal simplex, 2  Dual simplex, 3 Network simplex, 4 Barrier, 5 Sifting,
        6 Concurrent (Dual, Barrier, and Primal in opportunistic parallel mode; Dual and Barrier in deterministic parallel mode)*/
        cplex.setParam(IloCplex.IntParam.RootAlg,IloCplex.Algorithm.Concurrent);
        //cplex.setParam(IloCplex.Param.MIP.Strategy.NodeSelect, 0);
        //cplex.setParam(IloCplex.Param.MIP.Strategy.Branch, 1);
        //cplex.setParam(IloCplex.Param.MIP.Strategy.File.NodeFileInd,3);
        //cplex.setParam(IloCplex.Param.MIPList.MIPCutList.Cliques, 2);
        //cplex.setParam(IloCplex.Param.MIPList.MIPCutList.Covers,2);
        //cplex.getNcuts(IloCplex.CutType.CliqueCover);
        cplex.setParam(IloCplex.IntParam.Threads, 16);
        //cplex.setParam(IloCplex.IntParam.RootAlg, 3);
        //cplex.setParam(IloCplex.BooleanParam.Parallel, -1);
        //cplex.setParam(IloCplex.IntParam.VarSel, 4); //Branch based on pseudo reduced costs
        //cplex.setParam(IloCplex.IntParam.MIPEmphasis,1);
        //cplex.setParam(IloCplex.IntParam.HeurFreq,-1);
        //cplex.setParam(IloCplex.BooleanParam.PreInd, false); //  false is not to do presolve
        //cplex.setParam(IloCplex.IntParam.VarSel, 3);
        //cplex.setParam(IloCplex.BooleanParam.MemoryEmphasis, true);
        //cplex.setParam(IloCplex.Param.MIP.Strategy.File, 3);

        //z_f binary variable
        z = new IloNumVar[f];
        z = cplex.boolVarArray(f);
        w = new IloNumVar[maxOriginalItinerary][]; // w implemented as two dimensional array

        //y_g binary variable
        logger.info("Allocating y[i]");

        y = cplex.boolVarArray(numberOfConnectionArcs);


        //x_fk binary variable
        x = new IloNumVar[f][];
        for (int i = 0; i < f; i++) {
            int numCopies = currentNetwork.counterMap.get(i);
            x[i] = cplex.boolVarArray(numCopies);
            costFuel[i] =  new double[numCopies];
            costSwap[i] = new int[numCopies];
            costDelay[i] = new int[numCopies];
        }

        //v_pr integer variable
        v = new IloNumVar[maxOriginalItinerary][];

        //re-accommodation cost
        for (int i = 0; i < maxOriginalItinerary; i++) {
            // add one for the hypothetical itinerary. the last is hypothetical indicating other airlines
            int maxItineraries = currentNetwork.itineraryDetailsMap.get(i).paths.size() + 1;
            v[i] = cplex.intVarArray(maxItineraries, 0, 500);//Creates and returns a new array of n integer variables with the specified bounds.
            w[i] = cplex.boolVarArray(maxItineraries);
            costReaccommodation[i] = new double[maxItineraries];
            passengerDelays[i] = new int[maxItineraries];
            for (int col = 0; col < maxItineraries-1; col++) {
                costReaccommodation[i][col] = getReaccomodationConst(currentNetwork, i, col); //re-accommodation cost
                passengerDelays[i][col] = itineraryDetailsMap.get(i).pathDelays.get(col)/60;
            }
            costReaccommodation[i][maxItineraries-1] = recommodationParameterOtherAirline; // cost of switching to other airline
        }

        logger.info("Done creating x[i], y[i] and assigning fuel and swap costs");
        // initialization of fuel and swapping cost
        for (int arcNum = 0; arcNum < f; arcNum++) {
            int numCopies = currentNetwork.counterMap.get(arcNum);
            for (int col = 0; col < numCopies; col++) {
                costFuel[arcNum][col] = 1000000;
                costSwap[arcNum][col] = swapParameter;
            }
        }

        //fuel cost
        for(Map.Entry<String,NWa>entry1:currentNetwork.tailNWaMap.entrySet()){
            List<TopNetworkArcContainer> arcList=entry1.getValue().getTopNetworkArcContainerList();
            for(TopNetworkArcContainer arcContainer : arcList) {
                int i=arcContainer.arc1.index;
                int j=arcContainer.copyNum;
                costFuel[i][j]=arcContainer.arc1.fuelBurn * Double.parseDouble(configMap.get("fuel_weight"));
            }
        }

        //swap cost getting assigned here
        for(Map.Entry<String,NWa>entry1:tailNWaMap.entrySet()){
            String tailNum= entry1.getKey();
            List<TopNetworkArcContainer> arc=entry1.getValue().getTopNetworkArcContainerList();
            for(int i=0; i<arc.size();i++) {
                if(tailNum.equals(arc.get(i).arc1.tailNum)) {
                    costSwap[arc.get(i).arc1.index][arc.get(i).copyNum] =0;
                }
                if (!currentNetwork.tailToFleetType.get(tailNum).equals(arc.get(i).arc1.airType)) {
                    costSwap[arc.get(i).arc1.index][arc.get(i).copyNum] = SWAP_COST_INTER_FLEET; //make it larger
                }
            }
        }

        //delay cost
        for(Map.Entry<String,NWa>entry1:currentNetwork.tailNWaMap.entrySet()){
            List<TopNetworkArcContainer> arcList=entry1.getValue().getTopNetworkArcContainerList();
            for(TopNetworkArcContainer arcContainer : arcList) {
                int i = arcContainer.arc1.index;
                int j=arcContainer.copyNum;
                costDelay[i][j] = arcContainer.arc1.delay * delayParameter;
            }
        }

        //cancellation cost
        for (int row = 0; row < f; row++) {
            costCancel[row] = Integer.parseInt(configMap.get("cancel_cost")); // set to 8:fixed cost B728=43315, B763 =61453, A320=41961, MD90=43315 A319=34922 B738=43315
            // MD88=40337, B739=48729; B752=48729 B753=63348; B737=33569; B77L=78779 A333=79320 B744=101790 B764=66597 B772=78779
            //set to 6: A319=26192
            //set to 4: A319=17461

        }

        logger.info("Done assiging all the costs");


    }


    public void addObjCon(Map<String, String> configMap, NetworkForDisruptionForAllScenarios network)
            throws IloException, IOException {
        FileReader fp = null;
        final int f = network.number_of_flightlegs; //# of flight legs
        int start_time = Integer.parseInt(configMap.get("start_time"));
        int inter_time = Integer.parseInt(configMap.get("inter_time"));

        logger.info("Creating the first constraints");
        //1st constraint
        for (int i = 0; i < f; i++) {
            int numCopies = network.counterMap.get(i);
            double[] weights = new double[numCopies];
            //int[] priors = new int[numCopies];

            /*for (TopNetworkArcContainer topNetworkArcContainer: network.tailNWaMap.get(network.arcs.get(i).tailNum).getTopNetworkArcContainerList()){
                if (topNetworkArcContainer.arc1.index == i) {
                    priors[topNetworkArcContainer.copyNum] = 1;
                }
            }*/

            IloLinearNumExpr sumOfxz = cplex.linearNumExpr();
            for (int j = 0; j < numCopies; j++) {
                weights[j] = j;
                //  priors[j] = 0;
                if ((start_time < network.arcs.get(i).origTimeOfOriginalArc)) {
                    sumOfxz.addTerm(1, x[i][j]);
                }
                if (getCapacity(network,i, j) == 0) {
                    cplex.addEq(x[i][j],0).setName("makeZero"); // make these x_ij zero
                }
            }
            sumOfxz.addTerm(1, z[i]);
            cplex.addEq(sumOfxz, 1).setName("x_ijSum" + i);
            cplex.addSOS1(x[i], weights);
            //cplex.setPriorities(x[i],priors);
            //cplex.setParam(IloCplex.IntParam.Probe, 3);
            //cplex.setParam(IloCplex.DoubleParam.ProbeTime, 600);
            //cplex.addMIPStart(x[i],starts, IloCplex.MIPStartEffort.SolveMIP);
        }

        ///Read from file and create lists: nodenumber list, connection arc list for each NWa
        try {
            fp = new FileReader("allFleet" + File.separator + configMap.get("output_dir_name")+
                    File.separator + "connectionArcs" +File.separator+"connection_arcs.txt");
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        BufferedReader br = new BufferedReader(fp);
        String line = null;
        boolean connection_file_empty = true;
        try {
            line = br.readLine();
        } catch (IOException e) {
            e.printStackTrace();
        }
        if (line != null) {
            connection_file_empty = false;
        }

        int counter = 0;
        List<TopConnectionArc> connectionArcList;
        connectionArcList = new ArrayList<>();
        String tailNum = null;

        //2nd constraint : updated (5/20/2015)
        logger.info("Creating second constraints");
        while (true && !connection_file_empty) {
            String[] temp = null;
            if (line != null) {
                temp = line.trim().split(",");
            }
            if (temp != null && (Integer.parseInt(temp[0]) == counter)) {
                TopConnectionArc connectionArc = new TopConnectionArc();
                connectionArc.arcnumber = Integer.parseInt(temp[2]);
                connectionArc.orig_top_number = Integer.parseInt(temp[3]);
                connectionArc.dest_top_number = Integer.parseInt(temp[4]);
                connectionArcList.add(connectionArc);
                tailNum = temp[1];
            } else if ((line == null) || (Integer.parseInt(temp[0]) != counter)) {
                NWa nwa = network.tailNWaMap.get(tailNum);
                List<Node> nodesList = new ArrayList<>();
                nodesList    = nwa.getNodeList();
                Map nodeToIncomingArcMap = nodeToIncomingArc(connectionArcList);
                Map nodeToOutgoingArcMap = nodeToOutgoingArc(connectionArcList);
                for (Node node : nodesList) { //and going through for each node
                    IloLinearNumExpr sumOfyx = cplex.linearNumExpr();
                    List<Integer> index1 = NetworkUtils.getConnectionArcIndexFromMap(node, nodeToOutgoingArcMap); // ground arc which this node is origin
                    List<Integer> index2 = NetworkUtils.getConnectionArcIndexFromMap(node, nodeToIncomingArcMap); // node is destination
                    logger.trace(" index1 " + index1.size() + " index2 " + index2.size() + " node flag " + node.flagSn
                            + " arc num " + node.arcNumber + " flight tail " + node.nodenum + " loc " + node.loc);
                    //if node is tail then add it to the rhs
                    //if node is head then add it to lhs
                    int index3 = node.arcNumber;
                    int index4 = node.copyNumber;

                    //if start node, only outgoing arcs - move all rhs into lhs except s^n
                    if (node.flagSn == 1) {
                        for (int index : index1) { //outgoing
                            logger.trace("y[" + index + "] is connection arc sn");
                            sumOfyx.addTerm(-1, y[index]);
                        }
                        //cplex.addEq(sumOfyx, -1); //comment this and added next two
                        // We add a new bool variable array
                        sumOfyx.addTerm(1, cplex.boolVar());
                        cplex.addEq(sumOfyx, 0).setName("node1");
                    } else if (node.flagSn == 2) {
                        for (int index : index2) {
                            logger.trace("y[" + index + "] is connection arc dn");
                            sumOfyx.addTerm(1, y[index]);
                        }
                        //cplex.addEq(sumOfyx, 1); //comment this and added next two
                        // We add a new bool variable array
                        sumOfyx.addTerm(-1, cplex.boolVar());
                        cplex.addEq(sumOfyx, 0).setName("node2");
                    } else if (node.flagSn == 3) {
                        logger.trace("Node number is " + node.nodenum);
                        if (node.flight_tail == 1) {

                            if((start_time< network.arcs.get(index3).origTimeOfOriginalArc) &&
                                    (network.arcs.get(index3).origTimeOfOriginalArc<=inter_time)){
                                logger.trace("1.if: x[" + index3 + "][" + index4 + "]["+0+"]added to the outgoing org time " +
                                        network.arcs.get(index3).origTimeOfOriginalArc);
                                sumOfyx.addTerm(-1, x[index3][index4]);

                            }else if(inter_time <network.arcs.get(index3).origTimeOfOriginalArc ) {
                                logger.trace("2.elseif: x[" + index3 + "][" + index4 + "]"+"added to the outgoing time "
                                        + network.arcs.get(index3).origTimeOfOriginalArc);
                                sumOfyx.addTerm(-1, x[index3][index4]);
                            }
                        } else {
                            if((start_time < network.arcs.get(index3).origTimeOfOriginalArc) &&
                                    (network.arcs.get(index3).origTimeOfOriginalArc<=inter_time)){
                                logger.trace("3.if: x[" + index3 + "][" + index4 + "]"+"added to the incoming");
                                sumOfyx.addTerm(1, x[index3][index4]);

                            }else if(inter_time<network.arcs.get(index3).origTimeOfOriginalArc) {
                                logger.trace("4.elseif: x[" + index3 + "][" + index4 + "]"+"added to the incoming");
                                sumOfyx.addTerm(1, x[index3][index4]);
                            }
                        }
                        for (int index : index1) { //outgoing
                            logger.trace("y[" + index + "] is outgoing connection arc");
                            sumOfyx.addTerm(-1, y[index]);
                        }
                        for (int index : index2) {
                            logger.trace("y[" + index + "] is incoming connection arc");
                            sumOfyx.addTerm(1, y[index]);
                        }
                        IloNumVar tempBoolVar = cplex.boolVar();
                        sumOfyx.addTerm(-1, tempBoolVar); // we add a new bool variable
                        //Adding to the cost if intermediate node becomes the dn
                        objectiveFunction.addTerm(Integer.parseInt(configMap.get("cancel_cost"))*1.5,tempBoolVar);
                        mapOfBoolVar.put(node.arcNumber, tempBoolVar);
                        cplex.addEq(sumOfyx, 0).setName("balance"+index3);
                    }
                }

                if (line == null) {
                    br.close();
                    break;
                }
                logger.debug("tailNum: " + tailNum);
                nwa.setNodeList(null); //making node list null
                nwa.setSetOfFlightLegs(null); // make flight legs null
                connectionArcList = new ArrayList<>();
                TopConnectionArc connectionArc = new TopConnectionArc();
                connectionArc.arcnumber = Integer.parseInt(temp[2]);
                connectionArc.orig_top_number = Integer.parseInt(temp[3]);
                connectionArc.dest_top_number = Integer.parseInt(temp[4]);
                connectionArcList.add(connectionArc);
                tailNum = temp[1];
                counter++;
            }
            try {
                line = br.readLine();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        File fileToDelete = new File(("allFleet" + File.separator + configMap.get("output_dir_name")+
                File.separator + "connectionArcs" +File.separator+"connection_arcs.txt"));



        //if (fileToDelete.delete()) {
        //    logger.info("deleted connection arc file " + "connection_arcs.txt");
        //}

        File fdirToDelete = new File("allFleet"+ File.separator + configMap.get("output_dir_name")+
                File.separator + "connectionArcs");

        if (fdirToDelete.delete()) {
            logger.info("deleted connection directory ");
        }


        for (int ii = 0; ii < f; ii++) {
            objectiveFunction.addTerm(costCancel[ii], z[ii]);
            int numCopies = network.counterMap.get(ii);
            for (int j = 0; j < numCopies; j++) {
                if((start_time < network.arcs.get(ii).origTimeOfOriginalArc) &&
                        (network.arcs.get(ii).origTimeOfOriginalArc<=inter_time)){
                    objectiveFunction.addTerm((costFuel[ii][j] + costDelay[ii][j] + costSwap[ii][j]), x[ii][j]);

                }else if(inter_time <network.arcs.get(ii).origTimeOfOriginalArc) {
                    objectiveFunction.addTerm((costFuel[ii][j] + costDelay[ii][j]
                            + costSwap[ii][j]), x[ii][j]);
                }
            }
        }
        if (network.passengerFlag) {
            addObjPassenger(); // add objective for passenger
            addConstraintsPassenger(network); // add constraints for passenger
        }
    }

    /**
     * Add the passenger constraints
     * @param network
     * @throws IloException
     */
    public void addConstraintsPassenger(NetworkForDisruptionForAllScenarios network) throws IloException{
        final int f = network.number_of_flightlegs; //# of flight legs
        logger.info("Adding constraints for vpr<=np(1-wr) and negative slack");
        /**
         * These constraint says that the number of passengers of p on itinerary r is zero if that
         * itinerary is disrupted i.e. w_p = 1 as w_r >= z and if the flight gets cancelled then
         * w_r becomes 1. For hypothetical we have the same constraint but there won't be a z_i for
         * hypothetical itinerary so it will effectively say that vpr <= np for hypothetical
         */
        Map<String, IloNumVar> setOfAlreadyAdded = new HashMap<>();
        for(int i = 0; i < maxOriginalItinerary; i++) {
            for(int j =0; j < itineraryDetailsMap.get(i).paths.size(); j++) { //add one for hypothetical itinerary
                if (itineraryDetailsMap.get(i).paths.get(j).size() == 2) {
                    //Here we first add the negative slack constraint
                    int firstArcIndex = itineraryDetailsMap.get(i).paths.get(j).get(0)[0]; //get the index of first arc
                    int secondArcIndex = itineraryDetailsMap.get(i).paths.get(j).get(1)[0]; // get the index of sec arc
                    IloLinearNumExpr negSlack = cplex.linearNumExpr();

                    logger.info("Adding constraints for " + firstArcIndex + " " + secondArcIndex);
                    for (TopNetworkArc firstArc : network.mapOfSetofCopiesWithSameDelay.get(firstArcIndex)) {
                        if (setOfAlreadyAdded.get(firstArc.arcnumber+"-"+firstArcIndex+"-"+secondArcIndex) != null) {
                            break; // if the key exists then we have already added these pairs
                        }
                        for (Integer cp : network.mapOfListOfCopiesWithSameDelayAcrossNWAs.get(firstArc.arcnumber).keySet()) {
                            negSlack.addTerm(1.0, x[firstArcIndex][cp]);
                        }

                        for (NWa nWa: network.tailNWaMap.values()) {
                            for (TopNetworkArcContainer topNetworkArcContainer: nWa.getTopNetworkArcContainerList()) {
                                if (topNetworkArcContainer.arc1.index == secondArcIndex
                                        && topNetworkArcContainer.arc1.orig_time < firstArc.dest_time) {
                                    negSlack.addTerm(1.0, x[secondArcIndex][topNetworkArcContainer.copyNum]);
                                }
                            }
                        }

                        IloNumVar temp = cplex.boolVar();
                        cplex.addEq(negSlack, temp).setName("nT"+i+"_"+j);
                        setOfAlreadyAdded.put(firstArc.arcnumber+"-"+firstArcIndex+"-"+secondArcIndex, temp);
                    }
                }
            }

        }


        for(int i = 0; i < maxOriginalItinerary; i++) {
            int n_p = itineraryDetailsMap.get(i).numberOfPassengersInOriginalIt; //get the passenger Num from itineraryDetailsMap
            for(int j =0; j < itineraryDetailsMap.get(i).paths.size(); j++) { //add one for hypothetical itinerary
                if (itineraryDetailsMap.get(i).paths.get(j).size() == 2) {
                    //Here we first add the negative slack constraint
                    int firstArcIndex = itineraryDetailsMap.get(i).paths.get(j).get(0)[0]; //get the index of first arc
                    int secondArcIndex = itineraryDetailsMap.get(i).paths.get(j).get(1)[0]; // get the index of sec arc
                    for (TopNetworkArc firstArc : network.mapOfSetofCopiesWithSameDelay.get(firstArcIndex)) {
                        IloNumVar temp = setOfAlreadyAdded.get(firstArc.arcnumber + "-" + firstArcIndex + "-" + secondArcIndex);
                        IloLinearNumExpr negSlack = cplex.linearNumExpr();
                        negSlack.addTerm(1.0, temp);
                        negSlack.addTerm(-1.0, w[i][j]);
                        cplex.addLe(negSlack, 1.0).setName("nS" + firstArc.arcnumber + "_"+firstArcIndex + "_" + secondArcIndex);
                    }
                    // Here we add the constraint v_(pr) <= n_p(1-w_r)
                    IloLinearNumExpr ws = cplex.linearNumExpr();
                    ws.addTerm(v[i][j], 1);
                    ws.addTerm(w[i][j], n_p);
                    cplex.addLe(ws, n_p).setName("vpr<=" + i + " " + j);
                }
            }

        }



        /*logger.info("Adding constraints for np(1-wp)=vpp - eq(6) .. n(p) will be zero for not original iti");
        // Not useful
        for(int i = 0; i < maxOriginalItinerary; i++) {
            int n_p = itineraryDetailsMap.get(i).numberOfPassengersInOriginalIt;
            IloLinearNumExpr ws = cplex.linearNumExpr();
            ws.addTerm(w[i][itineraryDetailsMap.get(i).originalIndex], n_p);
            ws.addTerm(v[i][itineraryDetailsMap.get(i).originalIndex], 1);
            cplex.addEq(ws, n_p).setName("np(1-wp)" + i);
        }*/

        logger.info("Adding constraints for capacity - eq(7) and eq (9) and another amazing constraint");
        for(int i = 0; i < f; i++) {
            IloLinearNumExpr ws = cplex.linearNumExpr();
            Map<Integer, List<Integer>> itinenaryIndexMap = network.thetaDetailsMap.get(i);
            if (itinenaryIndexMap == null) {
                continue;
            }
            for (Map.Entry<Integer, List<Integer>> entry: itinenaryIndexMap.entrySet()) {
                Integer itiNum = entry.getKey();

                for(Integer itiVal : entry.getValue()) {
                    ws.addTerm(v[itiNum][itiVal],1); //for capacity

                    IloLinearNumExpr ws8 = cplex.linearNumExpr(); //constraint 8
                    //System.out.println(i + " used " + Arrays.toString(itineraryDetailsMap.get(itiNum).paths.get(itiVal).get(0))
                    //        + " " + Arrays.toString(itineraryDetailsMap.get(itiNum).paths.get(itiVal).get(1)));
                    ws8.addTerm(z[i], 1);
                    ws8.addTerm(w[itiNum][itiVal], -1);
                    //cplex.addLe(ws8, 0).setName("WpGreaterZf"+i);
                }
            }
            int numCopies = network.counterMap.get(i);
            for (int j = 0; j < numCopies;j++) {
                ws.addTerm(x[i][j], -1*getCapacity(network, i, j));
                //This constraint ensures that x[i][j] is zero if capacity is zero so that cannot be picked
                cplex.addLe(x[i][j], getCapacity(network,i,j)).setName("XijLessThanCap"+i+" "+j);
            }
            cplex.addLe(ws, 0).setName("CapacityVij"+i); //capacity constraint
        }
        logger.info("Creating vpr=np - eq(8) constraints");

        //Adding constraints for vpr=np - eq(7)
        for(int i = 0; i < maxOriginalItinerary; i++) {
            int n_p = itineraryDetailsMap.get(i).numberOfPassengersInOriginalIt;
            IloLinearNumExpr ws = cplex.linearNumExpr();
            for(int j =0; j < itineraryDetailsMap.get(i).paths.size(); j++) {
                ws.addTerm(v[i][j],1);
            }
            ws.addTerm(v[i][itineraryDetailsMap.get(i).paths.size()],1); // Adding the hypothetical itinerary term
            cplex.addEq(ws,n_p).setName("vpr=np" + i);
        }


    }

    /**
     * Adding the passenger constraints here
     * @throws IloException
     */
    public void addObjPassenger() throws IloException{
        //Adding the term pi_pr * v_pr
        for (int p=0; p<maxOriginalItinerary; p++) {
            for (int r = 0; r < itineraryDetailsMap.get(p).paths.size()+1; r++) { //Add one for hypothetical itinerary
                objectiveFunction.addTerm(costReaccommodation[p][r], v[p][r]);
            }

        }
    }

    public int solveModel(Map<String, String> configMap, NetworkForDisruptionForAllScenarios network) throws IloException, IOException{

        double[][] starts = new double[network.number_of_flightlegs][];
        int countFC = 0;
        for (int i = 0; i < network.number_of_flightlegs; i++) {
            int numCopies = network.counterMap.get(i);
            countFC += numCopies;
            double[] weights = new double[numCopies];
            starts[i] = new double[numCopies];
            for (int j = 0; j < numCopies; j++) {
                weights[j] = j;
                starts[i][j] = 0;
            }
        }
        if (configMap.get("useStart").equals("true")) {
            try {
                FileReader fp_it = new FileReader("allFleet" + File.separator + configMap.get("output_dir_name") +
                        File.separator + "realizedSchedule" + File.separator + "x_ij_allFleet_"+
                        configMap.get("start_time")+".txt");

                BufferedReader br_it = new BufferedReader(fp_it);
                String line;
                line = br_it.readLine();
                line = br_it.readLine();
                line = br_it.readLine();
                while ((line = br_it.readLine()) != null) {
                    if (line.equals("---")) {
                        break;
                    }
                    String splitValues[] = line.trim().split(" ");
                    int index = Integer.parseInt(splitValues[0]);
                    String cancelled = splitValues[4];
                    double cancelledVal = 0.0;
                    try {
                        cancelledVal = Double.parseDouble(cancelled);
                    } catch (NumberFormatException e) {
                        // do nothing here
                    }
                    if (cancelledVal < 0.9) { // not cancelled then get tail used
                        String tailUsed = splitValues[5];
                        Integer delay = Integer.parseInt(splitValues[10]);
                        int usedCopyNum = network.mapOfAllDelayCopies.get(delay).get(index).get(tailUsed).copyNum;
                        starts[index][usedCopyNum] = 1;
                    }
                }
            } catch (IOException e) {

            }

            FileReader fileIn = new FileReader(network.configMap.get("input_dir")
                    + "vij_"
                    + Integer.parseInt(network.configMap.get("start_time")) + ".csv");
            BufferedReader br_it = null;

            HashMap<Integer, Double> mapOfVpr = new HashMap<>();
            try {
                br_it = new BufferedReader(fileIn);

            } catch (Exception e) {
                e.printStackTrace();
            }
            String line;
            while ((line = br_it.readLine()) != null) {
                String splitValues[] = line.trim().split(",");
                Integer origItNum = Integer.parseInt(splitValues[0]);
                double passenger = Double.parseDouble(splitValues[1]);
                mapOfVpr.put(origItNum, passenger);
            }

            List<IloNumVar> startVarList = new ArrayList<>();
            List<Double> startValList = new ArrayList<>();
            for (int i = 0; i < network.number_of_flightlegs; ++i) {
                System.out.println("Adding starts");
                int numCopies = network.counterMap.get(i);
                boolean flagCancelled = true;
                for (int j = 0; j < numCopies; ++j) {
                    startVarList.add(x[i][j]);
                    startValList.add(starts[i][j]);
                    if (starts[i][j] == 1.0) {
                        flagCancelled = false;
                    }
                }
                startVarList.add(z[i]);
                if (flagCancelled) {
                    startValList.add(1.0);
                } else {
                    startValList.add(0.0);
                }
            }
            if (network.passengerFlag) {
                for (int k = 0; k < itineraryDetailsMap.size(); k++) {
                    int val = itineraryDetailsMap.get(k).orgNumInFile;
                    if (mapOfVpr.get(val) != null) {
                        if (mapOfVpr.get(val) > 0) {
                            startVarList.add(v[k][itineraryDetailsMap.get(k).originalIndex]);
                            startValList.add(mapOfVpr.get(val));
                        }
                    }
                }
            }
            double startVal[] = new double[startValList.size()];
            IloNumVar[] startVar = new IloNumVar[startVarList.size()];
            for (int i = 0; i < startValList.size(); i++) {
                startVal[i] = startValList.get(i);
                startVar[i] = startVarList.get(i);
            }
            cplex.addMIPStart(startVar, startVal, IloCplex.MIPStartEffort.Repair);
        }



        if (network.arcs.size() == 0) {
            //open read sn
            FileReader snfileOpen = null;

            snfileOpen = new FileReader(configMap.get("input_dir") + configMap.get("input_file_sn") + "_" + configMap.get("start_time")
                    + configMap.get("input_file_sn_format"));
            logger.info("opening Sn for writing the new Sn" + configMap.get("input_dir") + configMap.get("input_file_sn") + "_" + configMap.get("start_time")
                    + configMap.get("input_file_sn_format"));
            BufferedReader snbr = new BufferedReader(snfileOpen);

            File fileoutSn = new File(configMap.get("input_dir") + configMap.get("input_file_sn") + "_" + configMap.get("inter_time")
                    + configMap.get("input_file_sn_format"));
            FileOutputStream fosSn = null;
            try {
                fosSn = new FileOutputStream(fileoutSn);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            }
            //write sn
            BufferedWriter bwSn = new BufferedWriter(new OutputStreamWriter(fosSn));
            try {
                String lineInFile;
                while ((lineInFile = snbr.readLine()) != null) {
                    bwSn.write(lineInFile);
                    bwSn.write("\n");
                }
                bwSn.flush();
                bwSn.close();
            } catch (IOException e) {
                System.out.println("File opening error " + e);
            }
            return 0;

        }

        final int f=network.number_of_flightlegs;
        Map<String, List<String>> snMap = new HashMap<>();
        int start_time = Integer.parseInt(configMap.get("start_time"));
        int inter_time =Integer.parseInt(configMap.get("inter_time"));


        logger.info("Going to solve the model now");
        cplex.addMinimize(objectiveFunction);
        long start = System.currentTimeMillis();
        //cplex.exportModel("lpex1.lp");
        logger.info("Wrote the lp output file " + cplex.getNSOS1());

        if ( cplex.getNSOS1() > 0 ) {
            IloSOS1[] sos1 = new IloSOS1[cplex.getNSOS1()];
            int i = 0;
            for (Iterator sosit = cplex.SOS1iterator(); sosit.hasNext(); ++i) {
                sos1[i] = (IloSOS1)sosit.next();
            }
            cplex.use(new SOSbranch(sos1));
            System.out.println("using SOS branch callback for " +
                    sos1.length + " SOS1s");
        }
        boolean res = cplex.solve();
        long end = System.currentTimeMillis();
        logger.info("Total time taken for solve : " + (end - start) / (1000) + " secs");

        File fdir = new File("allFleet" + File.separator + configMap.get("output_dir_name"));
        if (!fdir.exists()) {
            Path path = Paths.get("allFleet" + File.separator + configMap.get("output_dir_name"));
            Files.createDirectories(path);
        }

        File fdir1 = new File("allFleet"+ File.separator + configMap.get("output_dir_name")+
                File.separator + "realizedSchedule");
        if (!fdir1.exists()) {
            Path path1 = Paths.get("allFleet"+ File.separator + configMap.get("output_dir_name")+
                    File.separator + "realizedSchedule");
            Files.createDirectories(path1);
        }

        File fout2 = new File("allFleet"+ File.separator + configMap.get("output_dir_name")+
                File.separator + "realizedSchedule" +File.separator+"x_ij_"
                + "allFleet" + "_" + configMap.get("start_time") + ".txt");
        File foutResult = new File("allFleet"+ File.separator + configMap.get("output_dir_name")+
                File.separator + "realizedSchedule" +File.separator
                + "realizedSchedule" + "_" + configMap.get("start_time") + "_" + configMap.get("inter_time") + ".txt");
        FileOutputStream fos2 = null;
        try {
            fos2 = new FileOutputStream(fout2);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        BufferedWriter bw2 = new BufferedWriter(new OutputStreamWriter(fos2));

        FileOutputStream fosResult = null;
        try {
            fosResult = new FileOutputStream(foutResult);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        BufferedWriter bwResult = new BufferedWriter(new OutputStreamWriter(fosResult));

        if (res) {
            System.out.println("obj= " + cplex.getObjValue());
            bw2.write("max copy window =" + configMap.get("max_holdingTime"));
            bw2.write("\ntotal cost of current and look ahead =" + cplex.getObjValue());
            bw2.write("\n---\n");
            int sum_fuel = 0;
            int sum_swap = 0;
            int sum_ci_changed = 0;
            int sum_delay = 0;
            int sum_depDelay_sht = 0;
            int sum_depDelay_long = 0;
            int sum_depDelay_med = 0;
            int sum_arrDelay_sht = 0;
            int sum_arrDelay_long = 0;
            int sum_arrDelay_med = 0;
            int total_cost_cancel = 0;
            int sum_longHaul = 0;
            int sum_medHaul = 0;
            int sum_shortHaul = 0;
            double sumCurrentTotalCost =0;
            double FinalTotal=0;
            int total_cancel=0;
            int aircraftAtDifferentLocation = 0;

            for (int forIter = 0; forIter < f; forIter++) {
                int numCopies = network.counterMap.get(forIter);
                boolean flagSelected = false;
                boolean flagCurrent = false;
                if (start_time < network.arcs.get(forIter).origTimeOfOriginalArc && network.arcs.get(forIter).origTimeOfOriginalArc <= inter_time) {
                    flagCurrent = true;
                    if (cplex.getValue(mapOfBoolVar.get(forIter)) > 0) {
                        aircraftAtDifferentLocation++;
                    }
                }
                for (int j = 0; j < numCopies; j++) {
                    //double[] finalConst = cplex.getValues(x[forIter][j]);//verify
                    //if (finalConst[scenarioIndex] > 0) {
                    if (cplex.getValue(x[forIter][j]) > 0 ) {
                        flagSelected = true;
                        String key = forIter + "-" + j;
                        String tailUsed = network.reverseLookUpForTailNumber.get(key); // which nwa this belongs to
                        NWa nwa = network.tailNWaMap.get(tailUsed);
                        if (nwa == null) {
                            System.out.println(tailUsed + " is null " + key);
                        }
                        List<TopNetworkArcContainer> containerList = nwa.getTopNetworkArcContainerList();
                        TopNetworkArcContainer resultArc = null;
                        for (TopNetworkArcContainer container : containerList) {
                            if (container.copyNum == j && container.arc1.index == forIter) {
                                resultArc = container;
                                break;
                            }
                        }
                        //System.out.println("Z["+forIter+"]=" + cplex.getValue(z[forIter][scenarioIndex])+" " + resultArc.arc1.tailNum);

                        //populate snMap here
                        if (flagCurrent) {
                            populateMapForSn(snMap, resultArc.arc1, tailUsed);
                        }
                        int resultDelay = resultArc.arc1.delay;
                        int resultarrDelay = resultArc.arc1.arrDelay;
                        int CI = resultArc.arc1.CI;
                        int fuel = resultArc.arc1.fuelBurn;
                        int swapHappened = 0;
                        if (!network.arcs.get(forIter).tailNum.equals(tailUsed)) {
                            swapHappened = 1;
                            sum_swap = sum_swap + swapHappened;
                        }
                        if (flagCurrent) {


                            sum_delay = sum_delay + resultDelay;
                            if (resultArc.arc1.haulType == 3) {
                                int resultdepDelay1 = resultArc.arc1.delay;
                                int resultarrDelay1 = resultArc.arc1.arrDelay;
                                sum_depDelay_long = sum_depDelay_long + resultdepDelay1;
                                sum_arrDelay_long = sum_arrDelay_long + resultarrDelay1;
                                sum_longHaul = sum_longHaul + 1;
                            }

                            if (resultArc.arc1.haulType == 2) {
                                int resultdepDelay2 = resultArc.arc1.delay;
                                int resultarrDelay2 = resultArc.arc1.arrDelay;
                                sum_depDelay_med = sum_depDelay_med + resultdepDelay2;
                                sum_arrDelay_med = sum_arrDelay_med + resultarrDelay2;
                                sum_medHaul = sum_medHaul + 1;
                            }

                            if (resultArc.arc1.haulType == 1) {
                                int resultdepDelay3 = resultArc.arc1.delay;
                                int resultarrDelay3 = resultArc.arc1.arrDelay;
                                sum_depDelay_sht = sum_depDelay_sht + resultdepDelay3;
                                sum_arrDelay_sht = sum_arrDelay_sht + resultarrDelay3;
                                sum_shortHaul = sum_shortHaul + 1;
                            }
                            sum_fuel = sum_fuel + fuel;
                            if (CI != 30) {
                                sum_ci_changed = sum_ci_changed + 1;
                            }
                        }
                        bw2.write((resultArc.arc1.index) + " " + (resultArc.arc1.originalArcNumber + 1) + " "
                                + resultArc.arc1.tailNum + " solved using " + tailUsed + "  " + "dep delay:  " + resultDelay + "  " + "arr delay:  " + resultarrDelay + "  " + "CI: " + CI + "  " + "fuel: " + fuel + " " + "swap: " + swapHappened + " " + "haul type: " + resultArc.arc1.haulType);
                        if ((start_time < resultArc.arc1.origTimeOfOriginalArc) && resultArc.arc1.origTimeOfOriginalArc <= (inter_time)) {
                            bwResult.write((resultArc.arc1.originalArcNumber + 1) + "," + resultArc.arc1.orig_ASQP + "," + resultArc.arc1.dest_ASQP + "," +
                                    resultArc.arc1.orig_time + "," + resultArc.arc1.dest_time + "," + resultArc.arc1.airType + "," + tailUsed);
                            bwResult.write("\n");
                        }
                    }

                }
                if (flagSelected) {
                    bw2.write("  " + "not cancelled: " + cplex.getValue(z[forIter]));
                    bw2.write("\n");
                    if (flagCurrent) {
                        sumCurrentTotalCost = sum_fuel * Double.parseDouble(configMap.get("fuel_weight")) + sum_delay * delayParameter + sum_swap * swapParameter;
                    }
                } else {
                    bw2.write((network.arcs.get(forIter).index) + " " + (network.arcs.get(forIter).originalArcNumber + 1) + " " + network.arcs.get(forIter).tailNum + " " + "cancelled: " + cplex.getValue(z[forIter]));
                    bw2.write("\n");
                    if(flagCurrent) {
                        total_cancel = total_cancel + 1;
                        total_cost_cancel = costCancel[forIter] * total_cancel;
                    }
                    //sumCurrentTotalCost = sum_fuel*Double.parseDouble(configMap.get("fuel_weight"))+sum_delay*10+sum_swap*500 + total_cost_cancel;
                }
                FinalTotal = sumCurrentTotalCost +total_cost_cancel;
            }
            bw2.write("---\n");
            bw2.write("total current cost:"+ FinalTotal +" " +"total dep delay_long:" + sum_depDelay_long + "  " + "total dep delay_med:" + sum_depDelay_med + "  " +"total dep delay_shrt:" + sum_depDelay_sht + "  "
                    + "total arrival delay_long:" + sum_arrDelay_long + " " + "total arrival delay_med:" + sum_arrDelay_med + " " + "total arrival delay_shrt:" + sum_arrDelay_sht+" " + "total fuel burn:"
                    + sum_fuel + "  " + "total swap:" + sum_swap + "  " + "total num cancellation:" + total_cancel  + " total_ci_change:" +  sum_ci_changed
                    + " Num longHaul:" + sum_longHaul + " " + "Num medHaul:" + sum_medHaul + " " 
                    + "Num shortHaul:" + sum_shortHaul + " "+ "sum_delay:" +sum_delay + " aircraft_different_loc:"+aircraftAtDifferentLocation);
            bw2.close();
            bwResult.close();

            //sub cost

            //cplex.end();

            //open sn file for reading and
            // read line by line and check in snMap
            //if not in map write the line as is
            //else update values and write the updated value to the new sn file
            FileReader snfp = null;

            snfp = new FileReader(configMap.get("input_dir") + configMap.get("input_file_sn") + "_" + configMap.get("start_time")
                    + configMap.get("input_file_sn_format"));
            logger.info("opening Sn for writing the new Sn" + configMap.get("input_dir") + configMap.get("input_file_sn") + "_" + configMap.get("start_time")
                    + configMap.get("input_file_sn_format"));
            BufferedReader snbr = new BufferedReader(snfp);

            File foutSn = new File(configMap.get("input_dir") + configMap.get("input_file_sn") + "_" + configMap.get("inter_time")
                    + configMap.get("input_file_sn_format"));
            FileOutputStream fosSn = null;
            try {
                fosSn = new FileOutputStream(foutSn);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            }
            BufferedWriter bwSn = new BufferedWriter(new OutputStreamWriter(fosSn));
            try {
                String lineInFile;
                while ((lineInFile = snbr.readLine()) != null) {
                    String splitValues[] = lineInFile.trim().split("\\s*,\\s*");
                    if (snMap.get(splitValues[6]) == null) {
                        bwSn.write(lineInFile);
                        bwSn.write("\n");
                    } else {
                        List list = snMap.get(splitValues[6]);
                        bwSn.write(splitValues[0] + "," + splitValues[1] + "," + splitValues[2] + "," + list.get(1) + "," + list.get(0) + "," + splitValues[5] + "," + splitValues[6] + "," + splitValues[7] + "," + splitValues[8]);
                        bwSn.write("\n");
                    }
                }
                bwSn.flush();
                bwSn.close();
            } catch (IOException e) {
                System.out.println("File opening error " + e);
            }

        } else {
            System.out.println("Model not solved " + cplex.getStatus() + cplex.isPrimalFeasible() + cplex.isDualFeasible());
            return -1;
        }
        return 0;
    }

    /**
     * This function will take in a map and an arc and tailNumber used and check if the arc tail number is already in the map
     * if it is there then it will update it else it will not do anything
     */
    public static void populateMapForSn(Map<String, List<String>> map, TopNetworkArc arc, String tailNumber) {
        List<String> result = map.get(tailNumber);
        if (result == null) {//first time no entry
            List<String> list = new ArrayList<>();
            list.add(String.valueOf(arc.dest_time));
            list.add(arc.dest_ASQP);
            map.put(tailNumber, list);
        } else { //not first time already entry is there so we need to compare
            if (Integer.parseInt(result.get(0)) <= arc.dest_time) {
                result.set(0, String.valueOf(arc.dest_time));
                result.set(1, arc.dest_ASQP);
            }

        }

    }

    /**
     * This function creates a map with key as the node number and value as the list of
     * connection arc's arc number which are incoming to this node
     *
     * @param connectionArcList
     * @return
     */
    public static Map<Integer, List<Integer>> nodeToIncomingArc(List<TopConnectionArc> connectionArcList) {
        Map<Integer, List<Integer>> nodeToIncomingArcMap = new HashMap<>();
        for (TopConnectionArc connectionArc : connectionArcList) {
            List<Integer> listOfIncoming = nodeToIncomingArcMap.get(connectionArc.dest_top_number);
            if (listOfIncoming == null) {
                List<Integer> listOfIncoming1 = new ArrayList<>();
                listOfIncoming1.add(connectionArc.arcnumber);
                nodeToIncomingArcMap.put(connectionArc.dest_top_number, listOfIncoming1);
            } else {
                listOfIncoming.add(connectionArc.arcnumber);
            }
        }
        return nodeToIncomingArcMap;
    }

    /**
     * This function creates a map with key as the node number and value as the list of
     * connection arc's arc number which are outgoing from this node
     *
     * @param connectionArcList
     * @return
     */
    public static Map<Integer, List<Integer>> nodeToOutgoingArc(List<TopConnectionArc> connectionArcList) {
        Map<Integer, List<Integer>> nodeToOutgoingArcMap = new HashMap<>();
        for (TopConnectionArc connectionArc : connectionArcList) {
            List<Integer> listOfOutgoing = nodeToOutgoingArcMap.get(connectionArc.orig_top_number);
            if (listOfOutgoing == null) {
                List<Integer> listOfOutgoing1 = new ArrayList<>();
                listOfOutgoing1.add(connectionArc.arcnumber);
                nodeToOutgoingArcMap.put(connectionArc.orig_top_number, listOfOutgoing1);
            } else {
                listOfOutgoing.add(connectionArc.arcnumber);
            }
        }
        return nodeToOutgoingArcMap;
    }
}
