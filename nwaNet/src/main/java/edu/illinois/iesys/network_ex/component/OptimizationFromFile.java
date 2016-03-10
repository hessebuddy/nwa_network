package edu.illinois.iesys.network_ex.component;

import ilog.concert.*;
import ilog.cplex.*;
import org.apache.log4j.Logger;

import java.io.*;
import java.util.*;

public class OptimizationFromFile {
    private static Logger logger = Logger.getLogger(Optimization.class);

    //public static void solveModel2(NetworkForDisruptionReducedNWa network, int scenario) throws IloException, IOException {
    public static void solveModel2(String fileName, NetworkForDisruption network, int scenario, String fleetType) throws IloException, IOException {
        FileReader fp = null;
        int numberOfConnectionArcs = network.getTotalNumConnArcs();
        System.out.println("numConnArcs="+numberOfConnectionArcs);
        final int k = network.maxCopyNum; //# of flight copies
        final int f = network.number_of_flightlegs; //# of flight legs

        System.out.println("number_of_flightlegs_considered f = "+ f + " max_copies k = " +k);

        Map<String, NWa> tailNWaMap =network.tailNWaMap;

        //final int f=network.leg_count ; //# of flight legs
        int[][] cost_fuel = new int[f][];
        int[][] cost_delay = new int[f][];
        int[][] cost_swap = new int[f][];
        int[] cost_cancel = new int[f];

        IloCplex cplex = new IloCplex();
        cplex.setParam(IloCplex.Param.MIP.Display, 4); //Decides what CPLEX reports to the screen
        //cplex.setParam(IloCplex.Param.TimeLimit, 600); //  seconds
//        cplex.setParam(IloCplex.Param.NodeAlgorithm,1);
        cplex.setParam(IloCplex.IntParam.DPriInd,2);
        /* IloCplex.Param.RootAlgorithm : 0 let CPLEX choose; default, 1	Primal simplex, 2	Dual simplex, 3 Network simplex, 4	Barrier, 5	Sifting,
        6 Concurrent (Dual, Barrier, and Primal in opportunistic parallel mode; Dual and Barrier in deterministic parallel mode)*/
        cplex.setParam(IloCplex.Param.RootAlgorithm, 0);
        cplex.setParam(IloCplex.Param.MIP.Strategy.NodeSelect, 0);
        cplex.setParam(IloCplex.Param.MIP.Strategy.Branch, 1);
        //cplex.setParam(IloCplex.Param.MIP.Strategy.File.NodeFileInd,3);
        cplex.setParam(IloCplex.Param.MIPList.MIPCutList.Cliques, 2);
        cplex.setParam(IloCplex.Param.MIPList.MIPCutList.Covers,2);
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

        //z_f binary variable
        IloNumVar[] z = cplex.boolVarArray(f);

        //y_g binary variable
        logger.info("Allocating y[i]");

        IloNumVar[] y = cplex.boolVarArray(numberOfConnectionArcs);

        //x_fk binary variable
        IloNumVar[][] x = new IloNumVar[f][];
        for (int i = 0; i < f; i++) {
            int numCopies = network.counterMap.get(i);

            x[i] = cplex.boolVarArray(numCopies);
            cost_fuel[i] =  new int[numCopies];
            cost_swap[i] = new int[numCopies];
            cost_delay[i] = new int[numCopies];
        }


        logger.info("Done creating x[i], y[i] and assigning fuel and swap costs");
        // initialization of fuel swapping cost
        for (int arcNum = 0; arcNum < f; arcNum++) {
            int numCopies = network.counterMap.get(arcNum);
            for (int col = 0; col < numCopies; col++) {
                cost_fuel[arcNum][col] = 1000000;
                cost_swap[arcNum][col] = 500;
            }
        }

        //fuel cost
        for(Map.Entry<String,NWa>entry1:network.tailNWaMap.entrySet()){
            List<TopNetworkArcContainer> arcList=entry1.getValue().getTopNetworkArcContainerList();
            for(TopNetworkArcContainer arcContainer : arcList) {
                int i=arcContainer.arc1.originalArcNumber;
                int j=arcContainer.copyNum;
                cost_fuel[i][j]=arcContainer.arc1.fuelBurn;
            }
        }

        //swap cost getting assigned here
        for(Map.Entry<String,NWa>entry1:tailNWaMap.entrySet()){
            String tailNum= entry1.getKey();
            List<TopNetworkArcContainer> arc=entry1.getValue().getTopNetworkArcContainerList();
            for(int i=0; i<arc.size();i++) {
                if(tailNum.equals(arc.get(i).arc1.tailNum)) {
                    cost_swap[arc.get(i).arc1.originalArcNumber][arc.get(i).copyNum] =0;
                }
            }
        }


        //delay cost
        for(Map.Entry<String,NWa>entry1:network.tailNWaMap.entrySet()){
            List<TopNetworkArcContainer> arcList=entry1.getValue().getTopNetworkArcContainerList();
            for(TopNetworkArcContainer arcContainer : arcList) {
                int i=arcContainer.arc1.originalArcNumber;
                int j=arcContainer.copyNum;
                cost_delay[i][j]=arcContainer.arc1.delay;
            }
        }

        //cancellation cost
        for (int row = 0; row < f; row++) {
            cost_cancel[row] = 20000; // fixed cost
        }

        logger.info("Done assiging all the costs");

        File file = new File("outputs"+ File.separator  + "constraint.txt");
        FileOutputStream outputStream = null;
        try {
            outputStream = new FileOutputStream(file);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(outputStream));
        logger.info("Creating the first constraints");
        //1st constraint
        for (int i = 0; i < f; i++) {
            IloLinearNumExpr sumOfxz = cplex.linearNumExpr();
            int numCopies = network.counterMap.get(i);
            for (int j = 0; j < numCopies; j++) {
                sumOfxz.addTerm(1, x[i][j]);
               /* if (k < network.counterMap.get(i)) {
                    bufferedWriter.write("1 ");
                    sumOfxz.addTerm(1, x[i][j]);
               } else {
                   bufferedWriter.write("0 ");
                }*/
            }
            //bufferedWriter.newLine();

            sumOfxz.addTerm(1, z[i]);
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
        int counter=0;
        int i=0;
        List<TopConnectionArc> connectionArcList;
        connectionArcList = new ArrayList<>();
        String tailNum=null;
        //bufferedWriter.close();
        //for(String type:HashSet)
        //2nd constraint : updated (5/20/2015)
        logger.info("creating second constraints");
        while(true) {
            String[] temp = null;
            if (line != null) {
                temp = line.trim().split(",");
            }
            if(temp != null  && Integer.parseInt(temp[0])==counter){
                //System.out.println("temp[0]=" + temp[0]);
                TopConnectionArc connectionArc = new TopConnectionArc();
                connectionArc.arcnumber = Integer.parseInt(temp[2]);
                connectionArc.orig_top_number=Integer.parseInt(temp[3]);
                connectionArc.dest_top_number=Integer.parseInt(temp[4]);
                connectionArcList.add(connectionArc);
                tailNum = temp[1];
            }
            else if((line==null) || (Integer.parseInt(temp[0])!=counter)){
                NWa nwa=network.tailNWaMap.get(tailNum);
                List<Node> nodesList = nwa.getNodeList();
                Map nodeToIncomingArcMap = nodeToIncomingArc(connectionArcList);
                Map nodeToOutgoingArcMap = nodeToOutgoingArc(connectionArcList);
                for (Node node : nodesList) { //and going through for each node
                    IloLinearNumExpr sumOfyx = cplex.linearNumExpr();
                    List<Integer> index1 = edu.illinois.iesys.network_ex.component.NetworkUtils.getConnectionArcIndexFromMap(node, connectionArcList, nodeToOutgoingArcMap); // ground arc which this node is origin
                    List<Integer> index2 = edu.illinois.iesys.network_ex.component.NetworkUtils.getConnectionArcIndexFromMap(node, connectionArcList, nodeToIncomingArcMap); // node is destination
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
                            sumOfyx.addTerm(-1, y[index]);
                        }
                        cplex.addEq(sumOfyx, -1);
                    } else if (node.flagSn == 2) {
                        for (int index : index2) {
                            sumOfyx.addTerm(1, y[index]);
                        }
                        cplex.addEq(sumOfyx, 1);
                    } else if (node.flagSn == 3) {
                        logger.trace("Node number is " + node.nodenum);
                        if (node.flight_tail == 1) {
                            logger.trace("x[" + index3 + "][" + index4 + "]added to the outgoing");
                            sumOfyx.addTerm(-1, x[index3][index4]);
                        } else {
                            logger.trace("x[" + index3 + "][" + index4 + "]added to the incoming");
                            sumOfyx.addTerm(1, x[index3][index4]);
                        }
                        for (int index : index1) { //outgoing
                            logger.trace("y[" + index + "] is outgoing connection arc");
                            sumOfyx.addTerm(-1, y[index]);
                        }
                        for (int index : index2) {
                            logger.trace("y[" + index + "] is incoming connection arc");
                            sumOfyx.addTerm(1, y[index]);
                        }
                        cplex.addEq(sumOfyx, 0);
                    }
                }

                if(line==null) {
                    br.close();
                    break;
                }
                logger.info("tailNum: " + tailNum);
                nwa.setNodeList(null); //making node list null
                //nwa.setTopNetworkArcContainerList(null); // set container list null
                nwa.setSetOfFlightLegs(null); // make flight legs null
                connectionArcList = new ArrayList<>();
                TopConnectionArc connectionArc = new TopConnectionArc();
                connectionArc.arcnumber = Integer.parseInt(temp[2]);
                connectionArc.orig_top_number=Integer.parseInt(temp[3]);
                connectionArc.dest_top_number=Integer.parseInt(temp[4]);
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

        logger.info("Creating the objective function");
        //Objective function
        IloLinearNumExpr objectiveFunction = cplex.linearNumExpr();
        for (int ii = 0; ii < f; ii++) {
            objectiveFunction.addTerm(cost_cancel[ii], z[ii]);
            int numCopies = network.counterMap.get(ii);
            for (int j = 0; j < numCopies; j++) {
                objectiveFunction.addTerm(cost_fuel[ii][j], x[ii][j]);
                objectiveFunction.addTerm(cost_delay[ii][j], x[ii][j]);
                objectiveFunction.addTerm(cost_swap[ii][j], x[ii][j]);
            }
        }

        File fout1 = new File("outputs"+ File.separator + "fuel_cost.txt");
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
                bw1.write(cost_fuel[arcNum][col] + " ");
            }
            bw1.write("\n");
        }

        bw1.close();
        logger.info("Going to solve the model now");
        cplex.addMinimize(objectiveFunction);
        long start = System.currentTimeMillis();
        cplex.exportModel("lpex1.lp");
        logger.info("Wrote the lp output file");
        boolean res =  cplex.solve();
        long end = System.currentTimeMillis();
        logger.info("Total time taken for solve : " + (end-start)/(1000) + " secs" );
        //File fout2 = new File("x_ij_MD90_"+scenario+".txt");
       //File fout2 = new File("outputs"+ File.separator  + "2days" +File.separator  +"B763"+File.separator  +"x_ij_"+ fileName + "_" +scenario+".txt");
       //File fout2 = new File("outputs"+ File.separator  + "2days" +File.separator  +"B763"+File.separator  +"depth"+ File.separator  +"x_ij_"+ fileName + "_" +scenario+".txt");
        //File fout2 = new File("outputs"+File.separator  +"2days" +File.separator  +fleetType+File.separator  +fleetType+"_ground"+"x_ij_"+ fileName + "_" +scenario+".txt");
        File fout2 = new File(fleetType+File.separator+"totalDelay"+File.separator+"_ground"+"x_ij_"+ fileName + "_" +scenario+".txt");
        //File fout2 = new File("outputs"+File.separator  +"1day"+File.separator +"B753"+File.separator+"B753_ground"+"x_ij_"+ fileName + "_" +scenario+".txt");
                FileOutputStream fos2 = null;
        try {
            fos2 = new FileOutputStream(fout2);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        BufferedWriter bw2 = new BufferedWriter(new OutputStreamWriter(fos2));

        if (res) {
            System.out.println("obj= " + cplex.getObjValue());
            int sum_fuel=0;
            int sum_swap=0;
            int sum_delay=0;
            int sum_arrDelay=0;
            int total_cost_cancel=0;
            for (int forIter = 0; forIter < f; forIter++) {
                double[] finalConst = cplex.getValues(x[forIter]);//verify
                int numCopies = network.counterMap.get(forIter);
                boolean flagSelected = false;
                for (int j = 0; j < numCopies; j++) {
                    //System.out.println(temp + " " +i + " " + j + " " + network.arcs.size());
                    //System.out.println("i:"+i + " j:"+j+" x[i][j]="+finalConst[j]);
                    if(finalConst[j] > 0) {
                        flagSelected = true;
                        String key = forIter + "-" +j;
                        String tailFromRev=network.reverseLookUpForTailNumber.get(key); // which nwa this belongs to
                        NWa nwa = network.tailNWaMap.get(tailFromRev);
                        if ( nwa == null ) {
                            System.out.println( tailFromRev + " is null " + key);
                        }
                        List<TopNetworkArcContainer> containerList = nwa.getTopNetworkArcContainerList();
                        TopNetworkArcContainer resultArc = null;
                        for(TopNetworkArcContainer container:containerList) {
                            if(container.copyNum == j && container.arc1.originalArcNumber == forIter) {
                                resultArc = container;
                                break;
                            }
                        }
                        int resultDelay = resultArc.arc1.delay;
                        int resultarrDelay = resultArc.arc1.arrDelay;
                        sum_delay = sum_delay + resultDelay;
                        sum_arrDelay = sum_arrDelay + resultarrDelay;
                        int CI = resultArc.arc1.CI;
                        int fuel = resultArc.arc1.fuelBurn;
                        sum_fuel = sum_fuel +fuel;
                        //bw2.write("i: " + forIter+ " j: " + j + " x[i][j]= " + finalConst[j] +" Tail Number:       " + tail );
                        int swapHappened = 0;
                        if (!network.arcs.get(forIter).tailNum.equals(tailFromRev)) {
                            swapHappened = 1;
                            sum_swap = sum_swap + swapHappened;
                        }
                        bw2.write((resultArc.arc1.originalArcNumber+1) + " " + tailFromRev + "   " +resultDelay+"  " + CI + "  " + fuel + " " + swapHappened+" ");
                    }
                    //bw3.write(network.arcs.get(temp + (cpArc.size() - 1) * i + j).originalArcNumber + " " + network.arcs.get(temp + (cpArc.size()  - 1) * i + j).copyNumber);
                }
                if (flagSelected) {
                    bw2.write( "  " + cplex.getValue(z[forIter]));
                } else {
                    bw2.write( (network.arcs.get(forIter).originalArcNumber +1 )+ " " + network.arcs.get(forIter).tailNum + "  " + cplex.getValue(z[forIter]));
                    total_cost_cancel = total_cost_cancel +  cost_cancel[forIter];
                }
                bw2.write("\n");
            }

            bw2.write("total delay:"+sum_delay+"  "+"total arrival delay:"+sum_arrDelay+" "+"total fuel burn:"+sum_fuel+"  " +"total swap:"+ sum_swap+"  "+"total cancel cost:"+total_cost_cancel/20000);
/*            for (int i1 = 0; i1 < network.getTotalNumConnArcs(); i1++) {
                if (cplex.getValue(y[i1]) > 0) {
                    TopConnectionArc conArc = network.reverseLookupForConnectionArc.get(i1);
                    bw2.write("y: " + i1 + " y[i1]= " + cplex.getValue(y[i1]) + " " + conArc.orig_top_number + " " + conArc.dest_top_number );
                    bw2.write("\n");
                }

                //bw3.write(network.arcs.get(temp + (cpArc.size() - 1) * i + j).originalArcNumber + " " + network.arcs.get(temp + (cpArc.size()  - 1) * i + j).copyNumber);
            } */
            bw2.close();
            cplex.end();
        }
        else{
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
     * This function creates a map with key as the node number and value as the list of
     * connection arc's arc number which are incoming to this node
     * @param connectionArcList
     * @return
     */
    public  static Map<Integer, List<Integer>> nodeToIncomingArc(List<TopConnectionArc> connectionArcList) {
        Map<Integer, List<Integer>> nodeToIncomingArcMap = new HashMap<>();
        for(TopConnectionArc connectionArc:connectionArcList){
            List<Integer> listOfIncoming = nodeToIncomingArcMap.get(connectionArc.dest_top_number);
            if(listOfIncoming == null){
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
     * @param connectionArcList
     * @return
     */
    public static Map<Integer, List<Integer>>  nodeToOutgoingArc(List<TopConnectionArc> connectionArcList) {
        Map<Integer, List<Integer>> nodeToOutgoingArcMap = new HashMap<>();
        for(TopConnectionArc connectionArc:connectionArcList){
            List<Integer> listOfOutgoing = nodeToOutgoingArcMap.get(connectionArc.orig_top_number);
            if(listOfOutgoing == null){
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
