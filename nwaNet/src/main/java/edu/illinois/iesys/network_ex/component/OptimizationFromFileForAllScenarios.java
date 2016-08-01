package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import ilog.concert.IloLPMatrix;
import ilog.concert.IloLinearNumExpr;
import ilog.concert.IloNumVar;
import ilog.cplex.IloCplex;
import org.apache.log4j.Logger;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class OptimizationFromFileForAllScenarios {
    private static Logger logger = Logger.getLogger(Optimization.class);

    //public static void solveModel2(NetworkForDisruptionReducedNWa network, int scenario) throws IloException, IOException {
    public static void solveModel2(Map<String, String> configMap, Map<Integer, NetworkForDisruptionForAllScenarios> networkMap) throws IloException, IOException {
        FileReader fp = null;
        Map<String, List<String>> snMap = new HashMap<>();
        String fleetType = configMap.get("fleet_type"); // output by fleet type
        String dirName = configMap.get("output_dir_name");
        String fuelWeight = configMap.get("fuel_weight");
        String cancelCost = configMap.get("cancel_cost");
        final int numScenario = networkMap.size();
        final int numScenarioIndex = 0;


        NetworkForDisruptionForAllScenarios networkForScenarioZero = networkMap.get(numScenarioIndex);
        int numberOfConnectionArcs = networkForScenarioZero.getTotalNumConnArcs();
        System.out.println("numConnArcs=" + numberOfConnectionArcs);
        final int k = networkForScenarioZero.maxCopyNum; //# of flight copies
        final int f = networkForScenarioZero.number_of_flightlegs; //# of flight legs

        System.out.println("number_of_flightlegs_considered f = " + f + " max_copies k = " + k);

        Map<String, NWa> tailNWaMap = networkForScenarioZero.tailNWaMap;

        double[][][] cost_fuel = new double[f][][];
        int[][][] cost_delay = new int[f][][];
        int[][][] cost_swap = new int[f][][];
        int[][] cost_cancel = new int[f][];

        IloCplex cplex = new IloCplex();
        //cplex.setParam(IloCplex.Param.MIP.Display, 4); //Decides what CPLEX reports to the screen
        //cplex.setParam(IloCplex.Param.TimeLimit, 600); //  seconds
//        cplex.setParam(IloCplex.Param.NodeAlgorithm,1);
        cplex.setParam(IloCplex.IntParam.DPriInd, 2);
        /* IloCplex.Param.RootAlgorithm : 0 let CPLEX choose; default, 1	Primal simplex, 2	Dual simplex, 3 Network simplex, 4	Barrier, 5	Sifting,
        6 Concurrent (Dual, Barrier, and Primal in opportunistic parallel mode; Dual and Barrier in deterministic parallel mode)*/
        //cplex.setParam(IloCplex.Param.RootAlgorithm, 0);
        //cplex.setParam(IloCplex.Param.MIP.Strategy.NodeSelect, 0);
        //cplex.setParam(IloCplex.Param.MIP.Strategy.Branch, 1);
        //cplex.setParam(IloCplex.Param.MIP.Strategy.File.NodeFileInd,3);
        //cplex.setParam(IloCplex.Param.MIPList.MIPCutList.Cliques, 2);
        //cplex.setParam(IloCplex.Param.MIPList.MIPCutList.Covers,2);
        //cplex.getNcuts(IloCplex.CutType.CliqueCover);
        //cplex.setParam(IloCplex.BooleanParam.Threads, 1);
        //cplex.setParam(IloCplex.BooleanParam.Parallel, -1);
        //cplex.setParam(IloCplex.IntParam.VarSel, 4); //Branch based on pseudo reduced costs
        //cplex.setParam(IloCplex.IntParam.MIPEmphasis,1);
        //cplex.setParam(IloCplex.IntParam.HeurFreq,-1);
        //cplex.setParam(IloCplex.BooleanParam.PreInd, false); //  false is not to do presolve
        //cplex.setParam(IloCplex.IntParam.VarSel, 3);
        //cplex.setParam(IloCplex.BooleanParam.MemoryEmphasis, true);
        //cplex.setParam(IloCplex.Param.MIP.Strategy.File, 3);

        logger.info("Creating the objective function");
        //Objective function
        IloLinearNumExpr objectiveFunction = cplex.linearNumExpr();

        //z_f binary variable
        IloNumVar[][] z = new IloNumVar[f][];
        for (int i = 0; i < f; i++) {
            z[i] = cplex.boolVarArray(numScenario);
            cost_cancel[i] = new int[numScenario];
        }
        //y_g binary variable
        logger.info("Allocating y[i]");

        IloNumVar[][] y = new IloNumVar[numberOfConnectionArcs][];
        for (int i = 0; i < numberOfConnectionArcs; i++) {
            y[i] = cplex.boolVarArray(numScenario);
        }

        //x_fk binary variable
        IloNumVar[][][] x = new IloNumVar[f][][];
        for (int i = 0; i < f; i++) {
            int numCopies = networkForScenarioZero.counterMap.get(i);
            System.out.println("i:" + i);
            System.out.println("numCopies:" + numCopies);
            cost_fuel[i] = new double[numCopies][]; // initialize the two dim array
            cost_swap[i] = new int[numCopies][]; // initialize the two dim array
            cost_delay[i] = new int[numCopies][]; // initialize the two dim array
            x[i] = new IloNumVar[numCopies][]; // initialize x
            for (int col = 0; col < numCopies; col++) {
                //System.out.println("col:" + col);
                x[i][col] = cplex.boolVarArray(numScenario);
                cost_fuel[i][col] = new double[numScenario];
                cost_swap[i][col] = new int[numScenario];
                cost_delay[i][col] = new int[numScenario];
            }
        }


        logger.info("Done creating x[i], y[i] and assigning fuel and swap costs");
        // initialization of fuel and swapping cost
        for (int arcNum = 0; arcNum < f; arcNum++) {
            int numCopies = networkForScenarioZero.counterMap.get(arcNum);
            for (int col = 0; col < numCopies; col++) {
                cost_fuel[arcNum][col] = new double[numScenario];
                cost_swap[arcNum][col] = new int[numScenario];
                for (int scn = 0; scn < numScenario; scn++) {
                    cost_fuel[arcNum][col][scn] = 1000000;
                    cost_swap[arcNum][col][scn] = 500;
                }
            }
        }

        //fuel cost
        for (Map.Entry<String, NWa> entry1 : networkForScenarioZero.tailNWaMap.entrySet()) {
            List<TopNetworkArcContainer> arcList = entry1.getValue().getTopNetworkArcContainerList();
            for (TopNetworkArcContainer arcContainer : arcList) {
                int i = arcContainer.arc1.index;
                int j = arcContainer.copyNum;
                for (int scn = 0; scn < numScenario; scn++) {
                    //cost_fuel[i][j]=arcContainer.arc1.fuelBurn;
                    //cost_fuel[i][j]=arcContainer.arc1.fuelBurn *0.52;
                    cost_fuel[i][j][scn] = arcContainer.arc1.fuelBurn * Double.parseDouble(fuelWeight);
                }
            }
        }

        //swap cost getting assigned here
        for (Map.Entry<String, NWa> entry1 : tailNWaMap.entrySet()) {
            String tailNum = entry1.getKey();
            List<TopNetworkArcContainer> arc = entry1.getValue().getTopNetworkArcContainerList();
            for (int i = 0; i < arc.size(); i++) {
                if (tailNum.equals(arc.get(i).arc1.tailNum)) {
                    for (int scn = 0; scn < numScenario; scn++) {
                        cost_swap[arc.get(i).arc1.index][arc.get(i).copyNum][scn] = 0;
                    }
                }
            }
        }


        //delay cost
        for (Map.Entry<String, NWa> entry1 : networkForScenarioZero.tailNWaMap.entrySet()) {
            List<TopNetworkArcContainer> arcList = entry1.getValue().getTopNetworkArcContainerList();
            for (TopNetworkArcContainer arcContainer : arcList) {
                int i = arcContainer.arc1.index;
                int j = arcContainer.copyNum;
                for (int scn = 0; scn < numScenario; scn++) {
                    cost_delay[i][j][scn] = arcContainer.arc1.delay * 10;
                }
            }
        }

        //cancellation cost
        for (int row = 0; row < f; row++) {
            for (int scn = 0; scn < numScenario; scn++) {
                cost_cancel[row][scn] = Integer.parseInt(cancelCost); // set to 8:fixed cost B728=43315, B763 =61453, A320=41961, MD90=43315 A319=34922 B738=43315
                // MD88=40337, B739=48729; B752=48729 B753=63348; B737=33569; B77L=78779 A333=79320 B744=101790 B764=66597 B772=78779
                //set to 6: A319=26192
                //set to 4: A319=17461
            }
        }

        logger.info("Done assiging all the costs");

        File file = new File("outputs" + File.separator + "constraint.txt");
        FileOutputStream outputStream = null;
        try {
            outputStream = new FileOutputStream(file);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        //constrint 0
        for (int fIndex = 0; fIndex < f; fIndex++) {
            if (((Integer.parseInt(configMap.get("start_time")) < networkForScenarioZero.arcs.get(fIndex).orig_time)) && (networkForScenarioZero.arcs.get(fIndex).orig_time <= Integer.parseInt(configMap.get("end_time")) )) {
                IloLinearNumExpr equalAcrossScenarios = cplex.linearNumExpr();
                int numCopies = networkForScenarioZero.counterMap.get(fIndex);
                for (int cIndex = 0; cIndex < numCopies; cIndex++) {
                    for (int qIndex = 1; qIndex < numScenario; qIndex++) {
                        equalAcrossScenarios.addTerm(1, x[fIndex][cIndex][qIndex - 1]);
                        equalAcrossScenarios.addTerm(-1, x[fIndex][cIndex][qIndex]);
                        cplex.addEq(equalAcrossScenarios, 0);
                    }

                }
            }
        }


        //for loop

        for (Map.Entry<Integer, NetworkForDisruptionForAllScenarios> entry : networkMap.entrySet()) {
            NetworkForDisruptionForAllScenarios networkFromMap = entry.getValue();
            Integer scenarioIndex = entry.getKey();

            logger.info("Creating the first constraints");
            //1st constraint
            for (int i = 0; i < f; i++) {
                IloLinearNumExpr sumOfxz = cplex.linearNumExpr();
                int numCopies = networkFromMap.counterMap.get(i);
                for (int j = 0; j < numCopies; j++) {
                    sumOfxz.addTerm(1, x[i][j][scenarioIndex]);
                }
                sumOfxz.addTerm(1, z[i][scenarioIndex]);
                cplex.addEq(sumOfxz, 1);
            }

            ///Read from file and create lists: nodenumber list, connection arc list for each NWa
            try {
                fp = new FileReader("connection_arcs.txt");
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            }
            BufferedReader br = new BufferedReader(fp);
            String line = null;
            try {
                line = br.readLine();
            } catch (IOException e) {
                e.printStackTrace();
            }
            int counter = 0;
            int i = 0;
            List<TopConnectionArc> connectionArcList;
            connectionArcList = new ArrayList<>();
            String tailNum = null;

            //2nd constraint : updated (5/20/2015)
            logger.info("creating second constraints");
            while (true) {
                String[] temp = null;
                if (line != null) {
                    temp = line.trim().split(",");
                }
                if (temp != null && Integer.parseInt(temp[0]) == counter) {
                    TopConnectionArc connectionArc = new TopConnectionArc();
                    connectionArc.arcnumber = Integer.parseInt(temp[2]);
                    connectionArc.orig_top_number = Integer.parseInt(temp[3]);
                    connectionArc.dest_top_number = Integer.parseInt(temp[4]);
                    connectionArcList.add(connectionArc);
                    tailNum = temp[1];
                } else if ((line == null) || (Integer.parseInt(temp[0]) != counter)) {
                    NWa nwa = networkFromMap.tailNWaMap.get(tailNum);
                    List<Node> nodesList = nwa.getNodeList();
                    Map nodeToIncomingArcMap = nodeToIncomingArc(connectionArcList);
                    Map nodeToOutgoingArcMap = nodeToOutgoingArc(connectionArcList);
                    for (Node node : nodesList) { //and going through for each node
                        IloLinearNumExpr sumOfyx = cplex.linearNumExpr();
                        List<Integer> index1 = NetworkUtils.getConnectionArcIndexFromMap(node, connectionArcList, nodeToOutgoingArcMap); // ground arc which this node is origin
                        List<Integer> index2 = NetworkUtils.getConnectionArcIndexFromMap(node, connectionArcList, nodeToIncomingArcMap); // node is destination
                        logger.trace(" index1 " + index1.size() + " index2 " + index2.size() + " node flag " + node.flagSn
                                + " arc num " + node.arcNumber + " flight tail " + node.nodenum + " loc " + node.loc);
                        //if node is tail then add it to the rhs
                        //if node is head then add it to lhs
                        int index3 = node.arcNumber;
                        int index4 = node.copyNumber;

                        //System.out.println(index1 + " " + index2 );
                        //if start node, only outgoing arcs - move all rhs into lhs except s^n
                        if (node.flagSn == 1) {
                            for (int index : index1) { //outgoing
                                sumOfyx.addTerm(-1, y[index][scenarioIndex]);
                            }
                            cplex.addEq(sumOfyx, -1);
                        } else if (node.flagSn == 2) {
                            for (int index : index2) {
                                sumOfyx.addTerm(1, y[index][scenarioIndex]);
                            }
                            cplex.addEq(sumOfyx, 1);
                        } else if (node.flagSn == 3) {
                            logger.trace("Node number is " + node.nodenum);
                            if (node.flight_tail == 1) {
                                logger.trace("x[" + index3 + "][" + index4 + "]added to the outgoing");
                                sumOfyx.addTerm(-1, x[index3][index4][scenarioIndex]);
                            } else {
                                logger.trace("x[" + index3 + "][" + index4 + "]added to the incoming");
                                sumOfyx.addTerm(1, x[index3][index4][scenarioIndex]);
                            }
                            for (int index : index1) { //outgoing
                                logger.trace("y[" + index + "] is outgoing connection arc");
                                sumOfyx.addTerm(-1, y[index][scenarioIndex]);
                            }
                            for (int index : index2) {
                                logger.trace("y[" + index + "] is incoming connection arc");
                                sumOfyx.addTerm(1, y[index][scenarioIndex]);
                            }
                            cplex.addEq(sumOfyx, 0);
                        }
                    }

                    if (line == null) {
                        br.close();
                        break;
                    }
                    logger.info("tailNum: " + tailNum);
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

            for (int ii = 0; ii < f; ii++) {
                objectiveFunction.addTerm(cost_cancel[ii][scenarioIndex], z[ii][scenarioIndex]);
                int numCopies = networkFromMap.counterMap.get(ii);
                for (int j = 0; j < numCopies; j++) {
                    objectiveFunction.addTerm(cost_fuel[ii][j][scenarioIndex], x[ii][j][scenarioIndex]);
                    objectiveFunction.addTerm(cost_delay[ii][j][scenarioIndex], x[ii][j][scenarioIndex]);
                    objectiveFunction.addTerm(cost_swap[ii][j][scenarioIndex], x[ii][j][scenarioIndex]);
                }
            }

            File fout1 = new File("outputs" + File.separator + "fuel_cost.txt");
            FileOutputStream fos1 = null;
            try {
                fos1 = new FileOutputStream(fout1);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            }

            BufferedWriter bw1 = new BufferedWriter(new OutputStreamWriter(fos1));
            for (int arcNum = 0; arcNum < f; arcNum++) {
                int numCopies = networkFromMap.counterMap.get(arcNum);
                for (int col = 0; col < numCopies; col++) {
                    bw1.write(cost_fuel[arcNum][col] + " ");
                }
                bw1.write("\n");
            }

            bw1.close();
        } //end for loop for scenarios
        logger.info("Going to solve the model now");
        cplex.addMinimize(objectiveFunction);
        long start = System.currentTimeMillis();
        cplex.exportModel("lpex1.lp");
        logger.info("Wrote the lp output file");
        boolean res = cplex.solve();
        long end = System.currentTimeMillis();
        logger.info("Total time taken for solve : " + (end - start) / (1000) + " secs");
        File fdir = new File(fleetType + File.separator + dirName);
        if (!fdir.exists()) {
            Path path = Paths.get(fleetType + File.separator + dirName);
            Files.createDirectories(path);
        }
        File fout2 = new File(fleetType + File.separator + dirName + File.separator + "_ground" + "x_ij_" + fleetType + "_" + 0 + ".txt");
        File foutResult = new File(configMap.get("input_dir") + "realizedSchedule" + "_" + configMap.get("start_time") + "_" + configMap.get("inter_time") + ".txt");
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
            int sum_fuel = 0;
            int sum_swap = 0;
            int sum_delay = 0;
            int sum_depDelay_long = 0;
            int sum_depDelay_med = 0;
            int sum_arrDelay = 0;
            int sum_arrDelay_long = 0;
            int sum_arrDelay_med = 0;
            int total_cost_cancel = 0;
            int sum_longHaul = 0;
            int sum_medHaul = 0;
            int sum_shortHaul = 0;
            NetworkForDisruptionForAllScenarios networkFromMap = networkMap.get(numScenarioIndex);
            int scenarioIndex = 0;
            for (int forIter = 0; forIter < f; forIter++) {
                int numCopies = networkFromMap.counterMap.get(forIter);
                boolean flagSelected = false;
                for (int j = 0; j < numCopies; j++) {
                    //System.out.println(temp + " " +i + " " + j + " " + networkForScenarioZero.arcs.size());
                    //System.out.println("i:"+i + " j:"+j+" x[i][j]="+finalConst[j]);
                    //double[] finalConst = cplex.getValues(x[forIter][j]);//verify
                    //if (finalConst[scenarioIndex] > 0) {
                    if (cplex.getValue(x[forIter][j][scenarioIndex]) > 0) {
                        flagSelected = true;
                        String key = forIter + "-" + j;
                        String tailFromRev = networkFromMap.reverseLookUpForTailNumber.get(key); // which nwa this belongs to
                        NWa nwa = networkFromMap.tailNWaMap.get(tailFromRev);
                        if (nwa == null) {
                            System.out.println(tailFromRev + " is null " + key);
                        }
                        List<TopNetworkArcContainer> containerList = nwa.getTopNetworkArcContainerList();
                        TopNetworkArcContainer resultArc = null;
                        for (TopNetworkArcContainer container : containerList) {
                            if (container.copyNum == j && container.arc1.index == forIter) {
                                resultArc = container;
                                break;
                            }
                        }
                        //populate snMap here
                        //put proper check here
                        if (Integer.parseInt(configMap.get("start_time")) <= resultArc.arc1.orig_time && resultArc.arc1.orig_time < Integer.parseInt(configMap.get("inter_time"))) {
                            //print the arcs in realized schedule
                            populateMapForSn(snMap, resultArc.arc1);
                        }

                        int resultDelay = resultArc.arc1.delay;
                        int resultarrDelay = resultArc.arc1.arrDelay;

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
                            sum_shortHaul = sum_shortHaul + 1;
                        }
                        int CI = resultArc.arc1.CI;
                        int fuel = resultArc.arc1.fuelBurn;
                        sum_fuel = sum_fuel + fuel;
                        //bw2.write("i: " + forIter+ " j: " + j + " x[i][j]= " + finalConst[j] +" Tail Number:       " + tail );
                        int swapHappened = 0;
                        if (!networkFromMap.arcs.get(forIter).tailNum.equals(tailFromRev)) {
                            swapHappened = 1;
                            sum_swap = sum_swap + swapHappened;
                        }
                        bw2.write((resultArc.arc1.index + 1) + " " + tailFromRev + "  " + "dep delay:  " + resultDelay + "  " + "arr delay:  " + resultarrDelay + "  " + "CI: " + CI + "  " + "fuel: " + fuel + " " + "swap: " + swapHappened + " " + "haul type: " + resultArc.arc1.haulType);
                        //bw2.write((resultArc.arc1.index+1) + " " + tailFromRev + "  " +"dep delay:  "+resultDelay+"  " +"arr delay:  "+resultarrDelay+"  "+"haul type: " + resultArc.arc1.haulType);
                        if ((Integer.parseInt(configMap.get("start_time")) < resultArc.arc1.orig_time) && resultArc.arc1.orig_time <= (Integer.parseInt(configMap.get("inter_time")))) {
                            bwResult.write((resultArc.arc1.index + 1) + "," + resultArc.arc1.orig_ASQP + "," + resultArc.arc1.dest_ASQP + "," +
                                    resultArc.arc1.orig_time + "," + resultArc.arc1.dest_time + "," + resultArc.arc1.airType + "," + resultArc.arc1.tailNum);
                        }
                    }
                    //bwSn.write(networkForScenarioZero.arcs.get(temp + (cpArc.size() - 1) * i + j).index + " " + networkForScenarioZero.arcs.get(temp + (cpArc.size()  - 1) * i + j).copyNumber);
                }
                if (flagSelected) {
                    bw2.write("  " + "not cancelled: " + cplex.getValue(z[forIter][scenarioIndex]));
                } else {
                    bw2.write((networkFromMap.arcs.get(forIter).index + 1) + " " + networkFromMap.arcs.get(forIter).tailNum + "  " + "cancelled: " + cplex.getValue(z[forIter][numScenarioIndex]));
                    total_cost_cancel = total_cost_cancel + cost_cancel[forIter][scenarioIndex];
                }
                bw2.write("\n");
                bwResult.write("\n");
            }

            //bw2.write("total dep delay:"+sum_delay+"  "+"total arrival delay:"+sum_arrDelay+" "+"total fuel burn:"+sum_fuel+"  " +"total swap:"+ sum_swap+"  "+"total cancel cost:"+total_cost_cancel/20000+" "+"Num longHaul:" +sum_longHaul+" "+"Num medHaul:" +sum_medHaul+" "+"Num shortHaul:" +sum_shortHaul);
            bw2.write("total dep delay_long:" + sum_depDelay_long + "  " + "total dep delay_med:" + sum_depDelay_med + "  " + "total arrival delay_long:" + sum_arrDelay_long + " " + "total arrival delay_med:" + sum_arrDelay_med + "total fuel burn:" + sum_fuel + "  " + "total swap:" + sum_swap + "  " + "total num of cancellation:" + total_cost_cancel / 20000 + " " + "Num longHaul:" + sum_longHaul + " " + "Num medHaul:" + sum_medHaul + " " + "Num shortHaul:" + sum_shortHaul);
/*            for (int i1 = 0; i1 < networkForScenarioZero.getTotalNumConnArcs(); i1++) {
                if (cplex.getValue(y[i1]) > 0) {
                    TopConnectionArc conArc = networkForScenarioZero.reverseLookupForConnectionArc.get(i1);
                    bw2.write("y: " + i1 + " y[i1]= " + cplex.getValue(y[i1]) + " " + conArc.orig_top_number + " " + conArc.dest_top_number );
                    bw2.write("\n");
                }

                //bwSn.write(networkForScenarioZero.arcs.get(temp + (cpArc.size() - 1) * i + j).index + " " + networkForScenarioZero.arcs.get(temp + (cpArc.size()  - 1) * i + j).copyNumber);
            } */
            bw2.close();
            bwResult.close();

            cplex.end();


            //open sn file for reading and
            // read line by line and check in snMap
            //if not in map write the line as is
            //else update values and write the updated value to the new sn file
            FileReader snfp = null;
            snfp = new FileReader(configMap.get("input_dir") + configMap.get("input_file_sn") + "_" + configMap.get("start_time") + configMap.get("input_file_sn_format"));
            BufferedReader snbr = new BufferedReader(snfp);

            File foutSn = new File(configMap.get("input_dir") + configMap.get("output_file_sn") + "_" + configMap.get("inter_time") + ".txt");
            //File fout2 = new File(fleetType+File.separator+"modified"+File.separator+"_haulType"+ file_shedule + "_" +scenario+".txt");
            //File fout2 = new File("outputs"+File.separator  +"1day"+File.separator +"B753"+File.separator+"B753_ground"+"x_ij_"+ file_shedule + "_" +scenario+".txt");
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
        }
            /*
        if(res) {
            double obj = cplex.getObjValue();
            cplex.end();
            System.out.println("obj="+obj);
        }*/
    }

    /**
     * This function will take in a map and an arc and check if the arc tail number is already in the map
     * if it is there then it will update it else it will not do anything
     */
    public static void populateMapForSn(Map<String, List<String>> map, TopNetworkArc arc) {
        String tailNumber = arc.tailNum;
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
