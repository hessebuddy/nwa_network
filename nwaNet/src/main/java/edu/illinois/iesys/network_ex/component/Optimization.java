package edu.illinois.iesys.network_ex.component;

import ilog.concert.*;
import ilog.cplex.*;
import org.apache.log4j.Logger;

import java.io.*;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;

public class Optimization {
    private static Logger logger = Logger.getLogger(Optimization.class);

    public static void solveModel2(Network1 network) throws IloException, IOException {
        int numberOfConnectionArcs = network.getTotalNumConnArcs();
        System.out.println("numConnArcs="+numberOfConnectionArcs);
        final int k = network.maxCopyNum; //# of flight copies
        final int f = network.number_of_flightlegs; //# of flight legs
        System.out.println("number_of_flightlegs_considered="+network.leg_count);

        Map<String, NWa> tailNWaMap =network.tailNWaMap;

        //final int f=network.leg_count ; //# of flight legs
        int[][] cost_fuel = new int[f][k];
        int[][] cost_delay = new int[f][k];
        int[][] cost_swap = new int[f][k];
        int[] cost_cancel = new int[f];

        IloCplex cplex = new IloCplex();

        //z_f binary variable
        IloNumVar[] z = new IloNumVar[f];

        //y_g binary variable
        IloNumVar[] y = new IloNumVar[numberOfConnectionArcs];

        //x_fk binary variable
        IloNumVar[][] x = new IloNumVar[f][k];
        for (int i = 0; i < f; i++) {
            z[i] = cplex.boolVar();
            for (int j = 0; j < k; j++) {
                x[i][j] = cplex.boolVar();
            }
        }

        for (int i = 0; i < numberOfConnectionArcs; i++) {
            y[i] = cplex.boolVar();
        }


        // initialization of fuel swapping cost
        for (int arcNum = 0; arcNum < f; arcNum++) {
            for (int col = 0; col < k; col++) {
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

        //swap cost
/*
        for(Map.Entry<String,NWa>entry1:tailNWaMap.entrySet()){
            String tailNum= entry1.getKey();
            List<TopNetworkArc> arc=entry1.getValue().getConnectionArcList();
            for(int i=0; i<arc.size();i++) {
                if(tailNum == arc.get(i).tailNum) {
                    cost_swap[arc.get(i).originalArcNumber][arc.get(i).copyNumber] =0;
                }
            }
        }
*/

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
            cost_cancel[row] = 60000000; // fixed cost
        }


        File file = new File("constraint.txt");
        FileOutputStream outputStream = null;
        try {
            outputStream = new FileOutputStream(file);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(outputStream));
        //1st constraint
        for (int i = 0; i < f; i++) {
            IloLinearNumExpr sumOfxz = cplex.linearNumExpr();
            for (int j = 0; j < k; j++) {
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
        //bufferedWriter.close();
        //for(String type:HashSet)
        //2nd constraint : updated (5/20/2015)
        for (Map.Entry <String, NWa> entry:network.tailNWaMap.entrySet()) {  //we write 2nd constraints for each aircraft type
            String tailNum = entry.getKey();
            NWa nwa = entry.getValue();
            List<Node> nodesList = nwa.getNodeList();
            //List<TopNetworkArc> connectionArcList=nwa.getConnectionArcList();
            List<TopConnectionArc> connectionArcList1=nwa.getConnectionArcList1();
            for (Node node:nodesList) { //and going through for each node
                IloLinearNumExpr sumOfyx = cplex.linearNumExpr();
                //List<Integer> index1 = edu.illinois.iesys.network_ex.component.NetworkUtils.getConnectionArcIndex(node, connectionArcList, "origin"); // ground arc which this node is origin
                //List<Integer> index2 = edu.illinois.iesys.network_ex.component.NetworkUtils.getConnectionArcIndex(node, connectionArcList, "dest");


                List<Integer> index1 = edu.illinois.iesys.network_ex.component.NetworkUtils.getConnectionArcIndexNew(node, connectionArcList1, "origin"); // ground arc which this node is origin
                List<Integer> index2 = edu.illinois.iesys.network_ex.component.NetworkUtils.getConnectionArcIndexNew(node, connectionArcList1, "dest");
                //System.out.println( " index1 " + index1.size() + " index2 " + index2.size() +" node flag "+node.flagSn
                //       +" arc num "+node.arcNumber +" flight tail "+node.nodenum + " loc " + node.loc);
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
                        logger.trace("y[" + index+"] is outgoing connection arc");
                        sumOfyx.addTerm(-1, y[index]);
                    }
                    for (int index : index2) {
                        logger.trace("y[" + index+"] is incoming connection arc");
                        sumOfyx.addTerm(1, y[index]);
                    }
                    cplex.addEq(sumOfyx, 0);
                }


            }
        }
        //Objective function
        IloLinearNumExpr objectiveFunction = cplex.linearNumExpr();
        for (int i = 0; i < f; i++) {
            objectiveFunction.addTerm(cost_cancel[i], z[i]);
            for (int j = 0; j < k; j++) {
                objectiveFunction.addTerm(cost_fuel[i][j], x[i][j]);
                objectiveFunction.addTerm(cost_delay[i][j], x[i][j]);
                objectiveFunction.addTerm(cost_swap[i][j], x[i][j]);
            }
        }

        File fout1 = new File("fuel_cost.txt");
        FileOutputStream fos1 = null;
        try {
            fos1 = new FileOutputStream(fout1);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        BufferedWriter bw1 = new BufferedWriter(new OutputStreamWriter(fos1));
        for (int arcNum = 0; arcNum < f; arcNum++) {
            for (int col = 0; col < k; col++) {
                bw1.write(cost_fuel[arcNum][col] + " ");
            }
            bw1.write("\n");
        }

        bw1.close();
        cplex.addMinimize(objectiveFunction);
        boolean res =  cplex.solve();
        File fout2 = new File("x_ij.txt");
        FileOutputStream fos2 = null;
        try {
            fos2 = new FileOutputStream(fout2);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        BufferedWriter bw2 = new BufferedWriter(new OutputStreamWriter(fos2));

        if (res) {
            System.out.println("obj= " + cplex.getObjValue());

            for (int i = 0; i < f; i++) {
                double[] finalConst = cplex.getValues(x[i]);//verify
                for (int j = 0; j < k; j++) {
                    //System.out.println(temp + " " +i + " " + j + " " + network.arcs.size());
                    //System.out.println("i:"+i + " j:"+j+" x[i][j]="+finalConst[j]);
                    if(finalConst[j] > 0) {
                        bw2.write("i: " + i + " j: " + j + " x[i][j]= " + finalConst[j]);
                        bw2.write("\n");
                    }
                    //bw3.write(network.arcs.get(temp + (cpArc.size() - 1) * i + j).originalArcNumber + " " + network.arcs.get(temp + (cpArc.size()  - 1) * i + j).copyNumber);
                }
            }
            for (int i = 0; i < network.getTotalNumConnArcs(); i++) {
                if (cplex.getValue(y[i]) > 0) {
                    TopConnectionArc conArc = network.reverseLookupForConnectionArc.get(i);
                    bw2.write("y: " + i + " y[i]= " + cplex.getValue(y[i]) + " " + conArc.orig_top_number + " " + conArc.dest_top_number );
                    bw2.write("\n");
                }

                //bw3.write(network.arcs.get(temp + (cpArc.size() - 1) * i + j).originalArcNumber + " " + network.arcs.get(temp + (cpArc.size()  - 1) * i + j).copyNumber);
            }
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
}