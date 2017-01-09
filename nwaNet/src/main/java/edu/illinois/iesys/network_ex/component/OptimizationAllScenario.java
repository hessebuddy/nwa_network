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

public class OptimizationAllScenario {
    private static Logger logger = Logger.getLogger(OptimizationAllScenario.class);
    public IloCplex cplex;
    public IloLinearNumExpr objectiveFunction;
    public IloLPMatrix lpMatrix;

    double[][][] cost_fuel;
    int[][][] cost_delay;
    int[][][] cost_swap;
    int[][] cost_cancel;
    IloNumVar[] x;
    int maxCopyNum; //# of flight copies
    int numberOfConnectionArcs; //# of total connection arcs
    int number_of_flightlegs;
    int numScenario;
    int totalSizeOfColumns;

    public OptimizationAllScenario(Map<String, String> configMap,
                                   NetworkForDisruptionForAllScenarios currentNetwork, int numScenario) throws IloException, IOException{
        this.numberOfConnectionArcs = currentNetwork.getTotalNumConnArcs();
        //System.out.println("numConnArcs=" + numberOfConnectionArcs);
        this.numberOfConnectionArcs = 2* numberOfConnectionArcs;


        final int k = currentNetwork.maxCopyNum; //# of flight copies
        this.maxCopyNum = k;
        final int f = currentNetwork.number_of_flightlegs; //# of flight legs
        this.number_of_flightlegs = currentNetwork.number_of_flightlegs;
        this.numScenario = numScenario;

        System.out.println("number_of_flightlegs_considered f = " + f + " max_copies k = " + k);

        Map<String, NWa> tailNWaMap = currentNetwork.tailNWaMap;

        cost_fuel = new double[f][][];
        cost_delay = new int[f][][];
        cost_swap = new int[f][][];
        cost_cancel = new int[f][];

        cplex = new IloCplex();
        lpMatrix = cplex.addLPMatrix();
        objectiveFunction = cplex.linearNumExpr();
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
        //cplex.setParam(IloCplex.IntParam.Threads, 8);
        //cplex.setParam(IloCplex.IntParam.ParallelMode, IloCplex.ParallelMode.Opportunistic);
        //cplex.setParam(IloCplex.BooleanParam.Parallel, -1);
        //cplex.setParam(IloCplex.IntParam.VarSel, 4); //Branch based on pseudo reduced costs
        //cplex.setParam(IloCplex.IntParam.MIPEmphasis,1);
        //cplex.setParam(IloCplex.IntParam.HeurFreq,-1);
        //cplex.setParam(IloCplex.BooleanParam.PreInd, false); //  false is not to do presolve
        //cplex.setParam(IloCplex.IntParam.VarSel, 3);
        //cplex.setParam(IloCplex.BooleanParam.MemoryEmphasis, true);
        //cplex.setParam(IloCplex.Param.MIP.Strategy.File, 3);

        logger.info("Creating the objective function");


        totalSizeOfColumns = (maxCopyNum*number_of_flightlegs)*numScenario
                             + numberOfConnectionArcs*numScenario
                             + number_of_flightlegs*numScenario;
        //x_fk binary variable
        x = cplex.boolVarArray(cplex.columnArray(lpMatrix, totalSizeOfColumns));//cplex.boolVarArray(totalSizeOfColumns);

        for (int i = 0; i < f; i++) {
            int numCopies = currentNetwork.counterMap.get(i);
            cost_cancel[i] = new int[numScenario];
            cost_fuel[i] = new double[numCopies][]; // initialize the two dim array
            cost_swap[i] = new int[numCopies][]; // initialize the two dim array
            cost_delay[i] = new int[numCopies][]; // initialize the two dim array
            for (int col = 0; col < numCopies; col++) {
                cost_fuel[i][col] = new double[numScenario];
                cost_swap[i][col] = new int[numScenario];
                cost_delay[i][col] = new int[numScenario];
            }
        }


        logger.info("Done creating x[i], y[i] and assigning fuel and swap costs");
        // initialization of fuel and swapping cost
        for (int arcNum = 0; arcNum < f; arcNum++) {
            int numCopies = currentNetwork.counterMap.get(arcNum);
            for (int col = 0; col < numCopies; col++) {
                cost_fuel[arcNum][col] = new double[numScenario];
                cost_swap[arcNum][col] = new int[numScenario];
                for (int scn = 0; scn < numScenario; scn++) {
                    cost_fuel[arcNum][col][scn] = 1000000;
                    cost_swap[arcNum][col][scn] = 500;
                    //cost_swap[arcNum][col][scn] = 0;
                }
            }
        }

        //fuel cost
        for (Map.Entry<String, NWa> entry1 : currentNetwork.tailNWaMap.entrySet()) {
            List<TopNetworkArcContainer> arcList = entry1.getValue().getTopNetworkArcContainerList();
            for (TopNetworkArcContainer arcContainer : arcList) {
                int i = arcContainer.arc1.index;
                int j = arcContainer.copyNum;
                for (int scn = 0; scn < numScenario; scn++) {
                    cost_fuel[i][j][scn] = arcContainer.arc1.fuelBurn * Double.parseDouble(configMap.get("fuel_weight"));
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
        for (Map.Entry<String, NWa> entry1 : currentNetwork.tailNWaMap.entrySet()) {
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
                cost_cancel[row][scn] = Integer.parseInt(configMap.get("cancel_cost")); // set to 8:fixed cost B728=43315, B763 =61453, A320=41961, MD90=43315 A319=34922 B738=43315
                // MD88=40337, B739=48729; B752=48729 B753=63348; B737=33569; B77L=78779 A333=79320 B744=101790 B764=66597 B772=78779
                //set to 6: A319=26192
                //set to 4: A319=17461
                System.out.println("cancel cost= " +cost_cancel[row][scn]);
            }
        }

        logger.info("Done assiging all the costs");


    }


    public void addObjCon(Map<String, String> configMap, NetworkForDisruptionForAllScenarios network, int scenarioIndex) throws IloException, IOException {
        FileReader fp = null;
        Map<String, List<String>> snMap = new HashMap<>();
        final int f = network.number_of_flightlegs; //# of flight legs
        int start_time = Integer.parseInt(configMap.get("start_time"));
        int inter_time =Integer.parseInt(configMap.get("inter_time"));

        logger.info("Creating the first constraints");
        //1st constraint
        double[][] valuesAllFirst = new double[f][];
        int[][] indexesAllFirst = new int[f][];
        double[] lhsFirst = new double[f];
        double[] rhsFirst = new double[f];
        for (int i = 0; i < f; i++) {
            List<Integer> indexes = new ArrayList<Integer>();
            List<Double> val = new ArrayList<Double>();

            int numCopies = network.counterMap.get(i);
            for (int j = 0; j < numCopies; j++) {
                if((start_time < network.arcs.get(i).origTimeOfOriginalArc) &&
                        (network.arcs.get(i).origTimeOfOriginalArc<=inter_time)) {
                    indexes.add(getCordForX(i,j,0));
                    //System.out.println(i + " " + j + " " + scenarioIndex + " " + getCordForX(i,j,scenarioIndex));
                    val.add(1.0);
                } else {
                    //System.out.println(i + " " + j + " " + scenarioIndex + " " + getCordForX(i,j,scenarioIndex));
                    indexes.add(getCordForX(i,j,scenarioIndex));
                    val.add(1.0);
                }
            }
            indexes.add(getCordForZ(i,scenarioIndex));
            val.add(1.0);
            indexesAllFirst[i] = convertIntegers(indexes);
            valuesAllFirst[i] = convertDoubles(val);
            lhsFirst[i] = 1;
            rhsFirst[i] = 1;
            //System.out.println(indexes.get(550) + " " + cplex.getNcols());
        }

        lpMatrix.addRows(lhsFirst, rhsFirst, indexesAllFirst, valuesAllFirst);


        ///Read from file and create lists: nodenumber list, connection arc list for each NWa
        try {
            fp = new FileReader(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name")+
                    File.separator + "connectionArcs" +File.separator+"connection_arcs_"+scenarioIndex+".txt");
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
                double[][] valuesAll = new double[nodesList.size()][];
                int[][] indexesAll = new int[nodesList.size()][];
                double[] lhs = new double[nodesList.size()];
                double[] rhs = new double[nodesList.size()];
                int forIterator = 0;
                for (Node node : nodesList) { //and going through for each node
                    List<Integer> indexes = new ArrayList<Integer>();
                    List<Double> val = new ArrayList<Double>();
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
                            indexes.add(getCordForY(index, scenarioIndex));
                            val.add(-1.0);
                        }
                        indexesAll[forIterator] = convertIntegers(indexes);
                        valuesAll[forIterator] = convertDoubles(val);
                        lhs[forIterator] = -1;
                        rhs[forIterator] = -1;
                    } else if (node.flagSn == 2) {
                        for (int index : index2) {
                            indexes.add(getCordForY(index, scenarioIndex));
                            val.add(1.0);
                        }
                        indexesAll[forIterator] = convertIntegers(indexes);
                        valuesAll[forIterator] = convertDoubles(val);
                        lhs[forIterator] = 1;
                        rhs[forIterator] = 1;
                    } else if (node.flagSn == 3) {
                        logger.trace("Node number is " + node.nodenum);
                        if (node.flight_tail == 1) {

                            if((start_time< network.arcs.get(index3).origTimeOfOriginalArc) &&
                                    (network.arcs.get(index3).origTimeOfOriginalArc<=inter_time)){
                                logger.trace("1.if: x[" + index3 + "][" + index4 + "]["+0+"]added to the outgoing org time " +
                                        network.arcs.get(index3).origTimeOfOriginalArc);
                                indexes.add(getCordForX(index3,index4,0));
                                val.add(-1.0);
                            }else if(inter_time <network.arcs.get(index3).origTimeOfOriginalArc ) {
                                logger.trace("2.elseif: x[" + index3 + "][" + index4 + "]["+scenarioIndex+"]added to the outgoing time "
                                        + network.arcs.get(index3).origTimeOfOriginalArc);
                                indexes.add(getCordForX(index3,index4,scenarioIndex));
                                val.add(-1.0);
                            }
                        } else {
                            if((start_time < network.arcs.get(index3).origTimeOfOriginalArc) &&
                                    (network.arcs.get(index3).origTimeOfOriginalArc<=inter_time)){
                                logger.trace("3.if: x[" + index3 + "][" + index4 + "]["+0+"]added to the incoming");
                                indexes.add(getCordForX(index3,index4,0));
                                val.add(1.0);
                            }else if(inter_time<network.arcs.get(index3).origTimeOfOriginalArc) {
                                logger.trace("4.elseif: x[" + index3 + "][" + index4 + "]["+scenarioIndex+"]added to the incoming");
                                indexes.add(getCordForX(index3,index4,scenarioIndex));
                                val.add(1.0);
                            }
                        }
                        for (int index : index1) { //outgoing
                            logger.trace("y[" + index + "] is outgoing connection arc");
                            indexes.add(getCordForY(index, scenarioIndex));
                            val.add(-1.0);
                        }
                        for (int index : index2) {
                            logger.trace("y[" + index + "] is incoming connection arc");
                            indexes.add(getCordForY(index, scenarioIndex));
                            val.add(1.0);
                        }
                        indexesAll[forIterator] = convertIntegers(indexes);
                        valuesAll[forIterator] = convertDoubles(val);
                        lhs[forIterator] = 0;
                        rhs[forIterator] = 0;
                    }
                    forIterator++;
                }
                lpMatrix.addRows(lhs, rhs, indexesAll, valuesAll);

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


        for (int ii = 0; ii < f; ii++) {
            objectiveFunction.addTerm(cost_cancel[ii][scenarioIndex], x[getCordForZ(ii, scenarioIndex)]);
            int numCopies = network.counterMap.get(ii);
            for (int j = 0; j < numCopies; j++) {
                if((start_time < network.arcs.get(ii).origTimeOfOriginalArc) &&
                        (network.arcs.get(ii).origTimeOfOriginalArc<=inter_time)){
                    objectiveFunction.addTerm(cost_fuel[ii][j][0], x[getCordForX(ii, j, 0)]);
                    objectiveFunction.addTerm(cost_delay[ii][j][0], x[getCordForX(ii, j, 0)]);
                    objectiveFunction.addTerm(cost_swap[ii][j][0], x[getCordForX(ii, j, 0)]);

                }else if(inter_time <network.arcs.get(ii).origTimeOfOriginalArc) {
                    objectiveFunction.addTerm(cost_fuel[ii][j][scenarioIndex], x[getCordForX(ii, j, scenarioIndex)]);
                    objectiveFunction.addTerm(cost_delay[ii][j][scenarioIndex], x[getCordForX(ii, j, scenarioIndex)]);
                    objectiveFunction.addTerm(cost_swap[ii][j][scenarioIndex], x[getCordForX(ii, j, scenarioIndex)]);
                }
            }
        }


        /*File fout1 = new File(configMap.get("fleet_type")+configMap.get("output_dir_name") + "fuel_cost.txt");
        FileOutputStream fos1 = null;
        try {
            fos1 = new FileOutputStream(fout1);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        BufferedWriter bw1 = new BufferedWriter(new OutputStreamWriter(fos1));
        for (int arcNum = 0; arcNum < f; arcNum++) {
            int numCopies = network.counterMap.get(arcNum);
            for (int col = 0; col < numCopies; col++) {
                for(int scen=0; scen<numScenario; scen++){
                    bw1.write(cost_fuel[arcNum][col][scen] + " ");
                }
            }
            bw1.write("\n");
        }

        bw1.close();*/
    }

    public int solveModel(Map<String, String> configMap, NetworkForDisruptionForAllScenarios network) throws IloException, IOException{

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

        int numScenario = Integer.parseInt(configMap.get("num_scenario"));
        final int f=network.number_of_flightlegs;
        Map<String, List<String>> snMap = new HashMap<>();
        int start_time = Integer.parseInt(configMap.get("start_time"));
        int inter_time =Integer.parseInt(configMap.get("inter_time"));


        logger.info("Going to solve the model now");
        cplex.addMinimize(objectiveFunction);
        long start = System.currentTimeMillis();
        //cplex.exportModel("lpex1.lp");
        logger.info("Wrote the lp output file");
        boolean res = cplex.solve();
        long end = System.currentTimeMillis();
        logger.info("Total time taken for solve : " + (end - start) / (1000) + " secs");

        File fdir = new File(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name"));
        if (!fdir.exists()) {
            Path path = Paths.get(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name"));
            Files.createDirectories(path);
        }

        File fdir1 = new File(configMap.get("fleet_type")+ File.separator + configMap.get("output_dir_name")+
                File.separator + "realizedSchedule" +"_"+numScenario + "_" + configMap.get("current_scenario"));
        if (!fdir1.exists()) {
            Path path1 = Paths.get(configMap.get("fleet_type")+ File.separator + configMap.get("output_dir_name")+
                    File.separator + "realizedSchedule" +"_"+numScenario + "_" + configMap.get("current_scenario"));
            Files.createDirectories(path1);
        }

        File fout2 = new File(configMap.get("fleet_type")+ File.separator + configMap.get("output_dir_name")+
                File.separator + "realizedSchedule" +"_"+numScenario + "_" + configMap.get("current_scenario") +File.separator+"x_ij_" + configMap.get("fleet_type") + "_" + configMap.get("start_time") + ".txt");
        File foutResult = new File(configMap.get("fleet_type")+ File.separator + configMap.get("output_dir_name")+
                File.separator + "realizedSchedule" +"_"+numScenario + "_" + configMap.get("current_scenario") +File.separator+ "realizedSchedule" + "_" + configMap.get("start_time") + "_" + configMap.get("inter_time") + ".txt");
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
            System.out.println("obj= " + cplex.getObjValue()/numScenario);
            bw2.write("max copy window =" + configMap.get("max_holdingTime"));
            bw2.write("\ntotal cost of current and look ahead =" + cplex.getObjValue()/numScenario);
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

            int scenarioIndex = 0;
            for (int forIter = 0; forIter < f; forIter++) {
                int numCopies = network.counterMap.get(forIter);
                boolean flagSelected = false;
                boolean flagCurrent = false;
                if (start_time < network.arcs.get(forIter).origTimeOfOriginalArc  &&
                        network.arcs.get(forIter).origTimeOfOriginalArc <= inter_time) {
                    flagCurrent = true;
                }
                for (int j = 0; j < numCopies; j++) {
                    if (cplex.getValue(x[getCordForX(forIter,j,scenarioIndex)]) > 0 ) {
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

                        if (flagCurrent) {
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
                                int resultdepDelay3 = resultArc.arc1.delay;
                                int resultarrDelay3 = resultArc.arc1.arrDelay;
                                sum_depDelay_sht = sum_depDelay_sht + resultdepDelay3;
                                sum_arrDelay_sht = sum_arrDelay_sht + resultarrDelay3;
                                sum_shortHaul = sum_shortHaul + 1;
                            }
                            int CI = resultArc.arc1.CI;
                            int fuel = resultArc.arc1.fuelBurn;
                            sum_fuel = sum_fuel + fuel;
                            int swapHappened = 0;
                            if (!network.arcs.get(forIter).tailNum.equals(tailUsed)) {
                                swapHappened = 1;
                                sum_swap = sum_swap + swapHappened;
                            }
                            if (CI != 30) {
                                sum_ci_changed = sum_ci_changed + 1;
                            }

                            bw2.write((resultArc.arc1.originalArcNumber + 1) + " "
                                    + resultArc.arc1.tailNum + " solved using " + tailUsed + "  " + "dep delay:  " + resultDelay + "  " + "arr delay:  " + resultarrDelay + "  " + "CI: " + CI + "  " + "fuel: " + fuel + " " + "swap: " + swapHappened + " " + "haul type: " + resultArc.arc1.haulType);
                            if ((start_time < resultArc.arc1.origTimeOfOriginalArc) && resultArc.arc1.origTimeOfOriginalArc <= (inter_time)) {
                                bwResult.write((resultArc.arc1.originalArcNumber + 1) + "," + resultArc.arc1.orig_ASQP + "," + resultArc.arc1.dest_ASQP + "," +
                                        resultArc.arc1.orig_time + "," + resultArc.arc1.dest_time + "," + resultArc.arc1.airType + "," + tailUsed);
                                bwResult.write("\n");
                            }
                        }
                    }

                }
                if (flagSelected && flagCurrent) {
                    bw2.write("  " + "not cancelled: " + cplex.getValue(x[getCordForZ(forIter, scenarioIndex)]));
                    bw2.write("\n");
                    sumCurrentTotalCost = sum_fuel*Double.parseDouble(configMap.get("fuel_weight"))+sum_delay*10+sum_swap*500;
                } else if(flagCurrent) {
                    bw2.write((network.arcs.get(forIter).arcnumber + 1) + " " + network.arcs.get(forIter).tailNum + "  " + "cancelled: " + cplex.getValue(x[getCordForZ(forIter, scenarioIndex)]));
                    bw2.write("\n");
                    total_cancel = total_cancel + 1;
                    total_cost_cancel = cost_cancel[forIter][scenarioIndex]*total_cancel;
                    //sumCurrentTotalCost = sum_fuel*Double.parseDouble(configMap.get("fuel_weight"))+sum_delay*10+sum_swap*500 + total_cost_cancel;
                }
                FinalTotal = sumCurrentTotalCost +total_cost_cancel;
            }
            bw2.write("---\n");
            bw2.write("total current cost:"+ FinalTotal +" " +"total dep delay_long:" + sum_depDelay_long + "  " + "total dep delay_med:" + sum_depDelay_med + "  " +"total dep delay_shrt:" + sum_depDelay_sht + "  "
                    + "total arrival delay_long:" + sum_arrDelay_long + " " + "total arrival delay_med:" + sum_arrDelay_med + " " + "total arrival delay_shrt:" + sum_arrDelay_sht+" " + "total fuel burn:"
                    + sum_fuel + "  " + "total swap:" + sum_swap + "  " + "total num cancellation:" + total_cancel  + " total_ci_change:" +  sum_ci_changed
                    + " Num longHaul:" + sum_longHaul + " " + "Num medHaul:" + sum_medHaul + " " + "Num shortHaul:" + sum_shortHaul + " "+ "sum_delay:" +sum_delay);
            bw2.close();
            bwResult.close();

            //sub cost

            cplex.end();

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

    /**
     * returns the coordinate of x_i_j_k mapped to a single dimensional array
     * @param f the flight number
     * @param k the copy number
     * @param scenario the scenario number
     * @return
     */
    public int getCordForX(int f, int k, int scenario) {
        return (maxCopyNum*number_of_flightlegs)*scenario+maxCopyNum*f+k;
    }

    /**
     * returns the coordinate of y_i_j mapped to a single dimensional array
     * @param connection the connection arc number
     * @param scenario the scenario number
     * @return
     */
    public int getCordForY(int connection, int scenario) {
        return (maxCopyNum*number_of_flightlegs)*numScenario+numberOfConnectionArcs*scenario + connection;
    }

    /**
     * returns the coordinate of z_i_j mapped to a single dimensional array
     * @param f the flight number
     * @param scenario the scenario number
     * @return
     */
    public int getCordForZ(int f, int scenario) {
        return (maxCopyNum*number_of_flightlegs)*numScenario+numberOfConnectionArcs*numScenario + number_of_flightlegs*scenario + f;
    }


    /**
     * converts arraylist of Integers to array of ints
     * @param integers
     * @return
     */
    public static int[] convertIntegers(List<Integer> integers)
    {
        int[] ret = new int[integers.size()];
        Iterator<Integer> iterator = integers.iterator();
        for (int i = 0; i < ret.length; i++)
        {
            ret[i] = iterator.next();
        }
        return ret;
    }

    /**
     * converts arraylist of Doubles to array of doubles
     * @param doubles
     * @return
     */
    public static double[] convertDoubles(List<Double> doubles)
    {
        double[] ret = new double[doubles.size()];
        Iterator<Double> iterator = doubles.iterator();
        for (int i = 0; i < ret.length; i++)
        {
            ret[i] = iterator.next().intValue();
        }
        return ret;
    }
}
