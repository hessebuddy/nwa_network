
package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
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


    double[][][] cost_fuel;
    int[][][] cost_delay;
    int[][][] cost_swap;
    int[][] cost_cancel;
    IloNumVar[][] y;
    IloNumVar[][][] x;
    IloNumVar[][][] x_planned;
    IloNumVar[][][] w;
    IloNumVar[][][] w_planned;
    IloNumVar[][] z;
    IloNumVar[][] z_planned;
    Map<Integer, IloLinearNumExpr> mapOfNewConstraints = new HashMap<>();

    int delay_parameter = 10;
    int swap_parameter = 500;
    int LARGE_NUMBER = 1000000000;
    public Map<Integer, NetworkForDisruptionForAllScenarios> scenariosMap;

    public OptimizationAllScenario(Map<String, String> configMap,
                                   NetworkForDisruptionForAllScenarios currentNetwork, int numScenario, Map<Integer, NetworkForDisruptionForAllScenarios> networkForDisruptionForAllScenariosMap) throws IloException, IOException {
        int numberOfConnectionArcs = currentNetwork.getTotalNumConnArcs();
        //System.out.println("numConnArcs=" + numberOfConnectionArcs);
        numberOfConnectionArcs = 2 * numberOfConnectionArcs;

        final int k = currentNetwork.maxCopyNum; //# of flight copies
        final int f = currentNetwork.maxOriginalArcNumber + 1; //# of flights considered in the schedule

        scenariosMap = networkForDisruptionForAllScenariosMap;


        System.out.println("number_of_flightlegs_considered f = " + f + " max_copies k = " + k);

        Map<String, NWa> tailNWaMap = currentNetwork.tailNWaMap;

        cost_fuel = new double[f][][];
        cost_delay = new int[f][][];
        cost_swap = new int[f][][];
        cost_cancel = new int[f][];

        cplex = new IloCplex();
        String listOfInterOne = configMap.get("inter_times");
        String[] listOfInter1 = listOfInterOne.split(",");
        for (int i = 0; i < listOfInter1.length; i++) {
            mapOfNewConstraints.put(Integer.parseInt(listOfInter1[i]), cplex.linearNumExpr());
        }
        objectiveFunction = cplex.linearNumExpr();
        //cplex.setParam(IloCplex.Param.MIP.Display, 4); //Decides what CPLEX reports to the screen
        //cplex.setParam(IloCplex.Param.TimeLimit, 600); //  seconds
//        cplex.setParam(IloCplex.Param.NodeAlgorithm,1);
        cplex.setParam(IloCplex.IntParam.DPriInd, 2);
        /* IloCplex.Param.RootAlgorithm : 0 let CPLEX choose; default, 1   Primal simplex, 2  Dual simplex, 3 Network simplex, 4 Barrier, 5 Sifting,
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
        z = new IloNumVar[f][];
        z_planned = new IloNumVar[f][];
        for (int i = 0; i < f; i++) {
            if (currentNetwork.counterMap.get(i) == null) {
                continue;
            }
            z[i] = cplex.boolVarArray(numScenario);
            z_planned[i] = cplex.boolVarArray(numScenario);
            cost_cancel[i] = new int[numScenario];
        }
        //y_g binary variable
        logger.info("Allocating y[i]");

        y = new IloNumVar[numberOfConnectionArcs][];
        for (int i = 0; i < numberOfConnectionArcs; i++) {
            y[i] = cplex.boolVarArray(numScenario);
        }


        //x_fk binary variable
        x = new IloNumVar[f][][];
        x_planned = new IloNumVar[f][][];
        //w_fk binary variable
        w = new IloNumVar[f][][];
        w_planned = new IloNumVar[f][][];
        for (int i = 0; i < f; i++) {
            if (currentNetwork.counterMap.get(i) == null) {
                continue;
            }
            int numCopies = currentNetwork.counterMap.get(i);
            cost_fuel[i] = new double[numCopies][]; // initialize the two dim array
            cost_swap[i] = new int[numCopies][]; // initialize the two dim array
            cost_delay[i] = new int[numCopies][]; // initialize the two dim array
            x[i] = new IloNumVar[numCopies][]; // initialize x
            x_planned[i] = new IloNumVar[numCopies][]; // initialize x_planned
            w[i] = new IloNumVar[numCopies][]; // initialize w
            w_planned[i] = new IloNumVar[numCopies][]; // initialize w
            for (int col = 0; col < numCopies; col++) {
                x[i][col] = cplex.boolVarArray(numScenario);
                x_planned[i][col] = cplex.boolVarArray(numScenario);
                w[i][col] = cplex.boolVarArray(numScenario);
                w_planned[i][col] = cplex.boolVarArray(numScenario);
                cost_fuel[i][col] = new double[numScenario];
                cost_swap[i][col] = new int[numScenario];
                cost_delay[i][col] = new int[numScenario];
            }
        }


        logger.info("Done creating x[i], y[i] and assigning fuel and swap costs");
        // initialization of fuel and swapping cost
        for (int arcNum = 0; arcNum < f; arcNum++) {
            if (currentNetwork.counterMap.get(arcNum) == null) {
                continue;
            }
            int numCopies = currentNetwork.counterMap.get(arcNum);
            for (int col = 0; col < numCopies; col++) {
                cost_fuel[arcNum][col] = new double[numScenario];
                cost_swap[arcNum][col] = new int[numScenario];
                for (int scn = 0; scn < numScenario; scn++) {
                    cost_fuel[arcNum][col][scn] = 1000000;
                    cost_swap[arcNum][col][scn] = swap_parameter;
                    //cost_swap[arcNum][col][scn] = 0;
                }
            }
        }

        //fuel cost
        for (Map.Entry<String, NWa> entry1 : currentNetwork.tailNWaMap.entrySet()) {
            List<TopNetworkArcContainer> arcList = entry1.getValue().getTopNetworkArcContainerList();
            for (TopNetworkArcContainer arcContainer : arcList) {
                int i = arcContainer.arc1.originalArcNumber;
                int j = arcContainer.copyNum;
                for (int scn = 0; scn < numScenario; scn++) {
                    cost_fuel[i][j][scn] = arcContainer.arc1.fuelBurn * Double.parseDouble(configMap.get("fuel_weight"));
                    /*System.out.println("fuel " + arcContainer.arc1.fuelBurn + " "
                            + arcContainer.arc1.orig_ASQP + " " + arcContainer.arc1.dest_ASQP + " " + i + " " + j + " " + cost_fuel[i][j][scn]);
 */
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
                        cost_swap[arc.get(i).arc1.originalArcNumber][arc.get(i).copyNum][scn] = 0;
                    }
                }
            }
        }


        //delay cost
        for (Map.Entry<String, NWa> entry1 : currentNetwork.tailNWaMap.entrySet()) {
            List<TopNetworkArcContainer> arcList = entry1.getValue().getTopNetworkArcContainerList();
            for (TopNetworkArcContainer arcContainer : arcList) {
                int i = arcContainer.arc1.originalArcNumber;
                int j = arcContainer.copyNum;
                for (int scn = 0; scn < numScenario; scn++) {
                    cost_delay[i][j][scn] = arcContainer.arc1.delay * delay_parameter;
                }
            }
        }

        //cancellation cost
        for (int row = 0; row < f; row++) {
            if (currentNetwork.counterMap.get(row) == null) {
                continue;
            }
            for (int scn = 0; scn < numScenario; scn++) {
                cost_cancel[row][scn] = Integer.parseInt(configMap.get("cancel_cost")); // set to 8:fixed cost B728=43315, B763 =61453, A320=41961, MD90=43315 A319=34922 B738=43315
                // MD88=40337, B739=48729; B752=48729 B753=63348; B737=33569; B77L=78779 A333=79320 B744=101790 B764=66597 B772=78779
                //set to 6: A319=26192
                //set to 4: A319=17461
            }
        }

        logger.info("Done assiging all the costs");


    }


    public void addObjCon(int equationNumber, Map<String, String> configMap,
                          NetworkForDisruptionForAllScenarios network, int scenarioIndex,
                          Integer interTime1,
                          Integer interTime2,
                          int totalAveragingScenarios)
            throws IloException, IOException {


        //fuel cost
        for (Map.Entry<String, NWa> entry1 : network.tailNWaMap.entrySet()) {
            List<TopNetworkArcContainer> arcList = entry1.getValue().getTopNetworkArcContainerList();
            for (TopNetworkArcContainer arcContainer : arcList) {
                int i = arcContainer.arc1.originalArcNumber;
                int j = arcContainer.copyNum;
                cost_fuel[i][j][scenarioIndex] = arcContainer.arc1.fuelBurn * Double.parseDouble(configMap.get("fuel_weight"));
                    /*System.out.println("fuel " + arcContainer.arc1.fuelBurn + " "
                            + arcContainer.arc1.orig_ASQP + " " + arcContainer.arc1.dest_ASQP + " " + i + " " + j + " " + cost_fuel[i][j][scn]);
 */
            }
        }

        //swap cost getting assigned here
        for (Map.Entry<String, NWa> entry1 : network.tailNWaMap.entrySet()) {
            String tailNum = entry1.getKey();
            List<TopNetworkArcContainer> arc = entry1.getValue().getTopNetworkArcContainerList();
            for (int i = 0; i < arc.size(); i++) {
                if (tailNum.equals(arc.get(i).arc1.tailNum)) {
                    cost_swap[arc.get(i).arc1.originalArcNumber][arc.get(i).copyNum][scenarioIndex] = 0;
                }
            }
        }


        //delay cost
        for (Map.Entry<String, NWa> entry1 : network.tailNWaMap.entrySet()) {
            List<TopNetworkArcContainer> arcList = entry1.getValue().getTopNetworkArcContainerList();
            for (TopNetworkArcContainer arcContainer : arcList) {
                int i = arcContainer.arc1.originalArcNumber;
                int j = arcContainer.copyNum;
                cost_delay[i][j][scenarioIndex] = arcContainer.arc1.delay * delay_parameter;
            }
        }

        FileReader fp = null;
        Map<String, List<String>> snMap = new HashMap<>();
        final int f = network.maxOriginalArcNumber + 1; //# of flight legs
        int start_time = Integer.parseInt(configMap.get("start_time"));


        //end of getting inter times


        logger.info("Creating the first constraints");
        //1st constraint
        for (int i = 0; i < f; i++) {
            if (network.counterMap.get(i) == null) {
                continue;
            }
            if (equationNumber == 6 || (equationNumber > 6 &&
                    (network.arcs.get(i).origTimeOfOriginalArc <= interTime1))) {
                IloLinearNumExpr sumOfxz = cplex.linearNumExpr();
                int numCopies = network.counterMap.get(i);
                for (int j = 0; j < numCopies; j++) {
                    sumOfxz.addTerm(1, x[i][j][0]);
                }
                sumOfxz.addTerm(1, z[i][scenarioIndex]);
                cplex.addEq(sumOfxz, 1).setName("first_"+scenarioIndex+"_" +i);
            } else if (equationNumber == 8 &&
                    (network.arcs.get(i).origTimeOfOriginalArc > interTime1)) {
                logger.debug("Adding new constraints for w's");
                IloLinearNumExpr sumOfxzEnd = cplex.linearNumExpr();
                for(Map.Entry<String, Map<Integer, List<TopNetworkArcContainer>>> stringMapEntry: network.topNetworkArcContainerMap.entrySet()) {
                    Map<Integer, List<TopNetworkArcContainer>> mapOfArcLists = stringMapEntry.getValue();
                    String whichTail = stringMapEntry.getKey();
                    for (int j = 0; j < mapOfArcLists.get(i).size(); j++) {
                        if (j == 0) {
                            IloLinearNumExpr sumOfxw = cplex.linearNumExpr();
                            int cpNum = mapOfArcLists.get(i).get(j).copyNum;
                            sumOfxw.addTerm(1, x[i][cpNum][scenarioIndex]);
                            cplex.addEq(sumOfxw, w[i][cpNum][scenarioIndex]).setName("sumxw8_"+i);
                        } else {
                            IloLinearNumExpr sumOfxw = cplex.linearNumExpr();
                            int cpNum = mapOfArcLists.get(i).get(j).copyNum;
                            int cpNumPrev = mapOfArcLists.get(i).get(j-1).copyNum;
                            sumOfxw.addTerm(1, x[i][cpNum][scenarioIndex]);
                            sumOfxw.addTerm(-1, w[i][cpNum][scenarioIndex]);
                            sumOfxw.addTerm(1, w[i][cpNumPrev][scenarioIndex]);
                            cplex.addEq(sumOfxw, 0).setName("sumxw1_8_"+i);

                            sumOfxw = cplex.linearNumExpr();
                            sumOfxw.addTerm(1, w[i][cpNumPrev][scenarioIndex]);
                            sumOfxw.addTerm(-1, w[i][cpNum][scenarioIndex]);
                            cplex.addLe(sumOfxw, 0).setName("sumxw2_8_"+i);
                        }
                        int origTime = mapOfArcLists.get(i).get(j).arc1.orig_time;

                        //sumOfxz.addTerm(orig_time, w[i][j][scenarioIndex]);
                        if (network.arcs.get(i - 1) != null && network.arcs.get(i - 1).tailNum.equals(network.arcs.get(i).tailNum)) {

                            IloLinearNumExpr sumOfxw = cplex.linearNumExpr();
                            IloLinearNumExpr sumOfxw1 = cplex.linearNumExpr();

                            int numCopiesEarlier = mapOfArcLists.get(i-1).size();
                            for (int jj = 0; jj < numCopiesEarlier; jj++) {
                                int destTime = mapOfArcLists.get(i-1).get(jj).arc1.dest_time;
                                int cpNumEarlier = mapOfArcLists.get(i-1).get(jj).copyNum;
                                if (network.arcs.get(i - 1).origTimeOfOriginalArc <= interTime1) {
                                    sumOfxw.addTerm(-1 * destTime, x[i - 1][cpNumEarlier][0]);
                                    sumOfxw1.addTerm(1 * destTime, x[i - 1][cpNumEarlier][0]);
                                    sumOfxw.addTerm(LARGE_NUMBER, x[i - 1][cpNumEarlier][0]);
                                } else {
                                    sumOfxw.addTerm(-1 * destTime, x[i - 1][cpNumEarlier][scenarioIndex]);
                                    sumOfxw1.addTerm(1 * destTime, x[i - 1][cpNumEarlier][scenarioIndex]);
                                    sumOfxw.addTerm(LARGE_NUMBER, x[i - 1][cpNumEarlier][scenarioIndex]);
                                }
                            }
                            int cpNum = mapOfArcLists.get(i).get(j).copyNum;
                            sumOfxw.addTerm(-1 * LARGE_NUMBER, w[i][cpNum][scenarioIndex]);
                            //sumOfxz.addTerm(-1 * LARGE_NUMBER, z[i - 1][scenarioIndex]);
                            //sumOfxz.addTerm(origTime, w[i][j][scenarioIndex]);
                            //cplex.addLe(sumOfxz, -1 * origTime - 0.1);
                            cplex.addLe(sumOfxw, -1 * origTime - 0.001 + LARGE_NUMBER).setName("xww8_"+i);
                            

                            sumOfxw1.addTerm(LARGE_NUMBER, w[i][cpNum][scenarioIndex]);
                            sumOfxw1.addTerm(-1*origTime,w[i][cpNum][scenarioIndex]); // new
                            //sumOfxz1.addTerm(-1*origTime,x[i][j][scenarioIndex]);
                            cplex.addLe(sumOfxw1, LARGE_NUMBER).setName("xw8_"+i); // new
                            //cplex.addLe(sumOfxw1, LARGE_NUMBER + origTime).setName("xw8_"+i); //old

                        } else if (network.arcs.get(i).tailNum.equals(whichTail)) {
                            int snTime = 0;
                            for (String line1 : network.snFileLines) {
                                Node sn = new Node();
                                String[] temp = line1.trim().split("\\s*,\\s*");
                                sn.arcNumber = Integer.parseInt(temp[0]);
                                sn.nodenum = Integer.parseInt(temp[2]);
                                sn.loc = temp[3];
                                sn.time = Integer.parseInt(temp[4]);
                                sn.aircraftTypeNode = temp[5];
                                sn.tailNumber = temp[6];
                                sn.flagSn = 1;
                                if (sn.tailNumber.equals(network.arcs.get(i).tailNum)) {
                                    snTime = sn.time;
                                    break;
                                }
                            }
                            IloLinearNumExpr sumOfxw = cplex.linearNumExpr();
                            //System.out.println("sn time " + snTime + " " + origTime);
                            int cpNum = mapOfArcLists.get(i).get(j).copyNum;
                            sumOfxw.addTerm(-1 * LARGE_NUMBER, w[i][cpNum][scenarioIndex]);
                            cplex.addLe(sumOfxw, snTime - 1 - origTime).setName("snEq8_"+i);

                        }
                    }
                    int endCp = mapOfArcLists.get(i).get(mapOfArcLists.get(i).size()-1).copyNum;
                    sumOfxzEnd.addTerm(1, w[i][endCp][scenarioIndex]);
                }
                sumOfxzEnd.addTerm(1, z[i][scenarioIndex]);
                cplex.addEq(sumOfxzEnd, 1).setName("endzw8_"+i);
            } else if (equationNumber == 7 &&
                    (network.arcs.get(i).origTimeOfOriginalArc > interTime1)) {
                IloLinearNumExpr sumOfwzEnd = cplex.linearNumExpr();
                IloLinearNumExpr sumOfwzEndPlanned = cplex.linearNumExpr();
                for(Map.Entry<String, Map<Integer, List<TopNetworkArcContainer>>> stringMapEntry: network.topNetworkArcContainerMap.entrySet()) {
                    Map<Integer, List<TopNetworkArcContainer>> mapOfArcLists = stringMapEntry.getValue();
                    String whichTail = stringMapEntry.getKey();
                    logger.debug("Adding scenario 2");
                    logger.debug("Adding new constraints for w's");
                    IloLinearNumExpr zPlannedLess = cplex.linearNumExpr();
                    zPlannedLess.addTerm(1, z_planned[i][scenarioIndex]);
                    zPlannedLess.addTerm(-1, z[i][scenarioIndex]);
                    cplex.addEq(zPlannedLess, 0);
                    for (int j = 0; j < mapOfArcLists.get(i).size(); j++) {
                        if (j == 0) {
                            int cpNum = mapOfArcLists.get(i).get(j).copyNum;
                            IloLinearNumExpr sumOfxw = cplex.linearNumExpr();
                            sumOfxw.addTerm(1, x[i][cpNum][scenarioIndex]);
                            cplex.addEq(sumOfxw, w[i][cpNum][scenarioIndex]);
                            //now add planned
                            sumOfxw = cplex.linearNumExpr();
                            sumOfxw.addTerm(1, x_planned[i][cpNum][scenarioIndex]);
                            cplex.addEq(sumOfxw, w_planned[i][cpNum][scenarioIndex]);
                        } else {
                            IloLinearNumExpr sumOfxw = cplex.linearNumExpr();
                            int cpNum = mapOfArcLists.get(i).get(j).copyNum;
                            int cpNumPrev = mapOfArcLists.get(i).get(j-1).copyNum;
                            sumOfxw.addTerm(1, x[i][cpNum][scenarioIndex]);
                            sumOfxw.addTerm(-1, w[i][cpNum][scenarioIndex]);
                            sumOfxw.addTerm(1, w[i][cpNumPrev][scenarioIndex]);
                            cplex.addEq(sumOfxw, 0);

                            sumOfxw = cplex.linearNumExpr();
                            sumOfxw.addTerm(1, w[i][cpNumPrev][scenarioIndex]);
                            sumOfxw.addTerm(-1, w[i][cpNum][scenarioIndex]);
                            cplex.addLe(sumOfxw, 0);

                            //Now for the planned
                            sumOfxw = cplex.linearNumExpr();
                            sumOfxw.addTerm(1, x_planned[i][cpNum][scenarioIndex]);
                            sumOfxw.addTerm(-1, w_planned[i][cpNum][scenarioIndex]);
                            sumOfxw.addTerm(1, w_planned[i][cpNumPrev][scenarioIndex]);
                            cplex.addEq(sumOfxw, 0);

                            sumOfxw = cplex.linearNumExpr();
                            sumOfxw.addTerm(1, w_planned[i][cpNumPrev][scenarioIndex]);
                            sumOfxw.addTerm(-1, w_planned[i][cpNum][scenarioIndex]);
                            cplex.addLe(sumOfxw, 0);

                        }
                        int origTime = mapOfArcLists.get(i).get(j).arc1.orig_time_planned;
                        //sumOfxz.addTerm(orig_time, w[i][j][scenarioIndex]);
                        if (network.arcs.get(i - 1) != null && network.arcs.get(i - 1).tailNum.equals(network.arcs.get(i).tailNum)) {

                            IloLinearNumExpr sumOfwx = cplex.linearNumExpr();
                            IloLinearNumExpr sumOfwx1 = cplex.linearNumExpr();
                            int numCopiesEarlier = mapOfArcLists.get(i-1).size();
                            for (int jj = 0; jj < numCopiesEarlier; jj++) {
                                int cpNumEarlier = mapOfArcLists.get(i-1).get(jj).copyNum;
                                int destTime = mapOfArcLists.get(i-1).get(jj).arc1.dest_time;
                                if (network.arcs.get(i - 1).origTimeOfOriginalArc <= interTime1) {
                                    sumOfwx.addTerm(-1 * destTime, x[i - 1][cpNumEarlier][0]);
                                    sumOfwx1.addTerm(1 * destTime, x[i - 1][cpNumEarlier][0]);
                                    sumOfwx.addTerm(LARGE_NUMBER, x[i - 1][cpNumEarlier][0]);
                                } else {
                                    sumOfwx.addTerm(-1 * destTime, x[i - 1][cpNumEarlier][scenarioIndex]);
                                    sumOfwx1.addTerm(1 * destTime, x[i - 1][cpNumEarlier][scenarioIndex]);
                                    sumOfwx.addTerm(LARGE_NUMBER, x[i - 1][cpNumEarlier][scenarioIndex]);
                                }
                            }
                            int cpNum = mapOfArcLists.get(i).get(j).copyNum;

                            sumOfwx.addTerm(-1 * LARGE_NUMBER, w[i][cpNum][scenarioIndex]);
                            //sumOfxz.addTerm(origTime, w_planned[i][j][scenarioIndex]);
                            //sumOfxz.addTerm(-1 * LARGE_NUMBER, z[i - 1][scenarioIndex]);
                            cplex.addLe(sumOfwx, -1 * origTime - 0.001 + LARGE_NUMBER).setName("sumOfwx7_"+i);


                            sumOfwx1.addTerm(LARGE_NUMBER, w[i][cpNum][scenarioIndex]);
                            //sumOfxz1.addTerm(-1*origTime,x_planned[i][j][scenarioIndex]);
                            sumOfwx1.addTerm(-1*origTime,w[i][cpNum][scenarioIndex]); // new
                            cplex.addLe(sumOfwx1, LARGE_NUMBER).setName("sumOfwx_planned_7_"+i); //new

                            //cplex.addLe(sumOfwx1, LARGE_NUMBER + origTime).setName("sumOfwx_planned_7_"+i); //old

                        } else if (network.arcs.get(i).tailNum.equals(whichTail)) {
                            int snTime = 0;
                            for (String line1 : network.snFileLines) {
                                Node sn = new Node();
                                String[] temp = line1.trim().split("\\s*,\\s*");
                                sn.arcNumber = Integer.parseInt(temp[0]);
                                sn.nodenum = Integer.parseInt(temp[2]);
                                sn.loc = temp[3];
                                sn.time = Integer.parseInt(temp[4]);
                                sn.aircraftTypeNode = temp[5];
                                sn.tailNumber = temp[6];
                                sn.flagSn = 1;
                                if (sn.tailNumber.equals(network.arcs.get(i).tailNum)) {
                                    snTime = sn.time;
                                    break;
                                }
                            }
                            IloLinearNumExpr sumOfxz = cplex.linearNumExpr();
                            //System.out.println("sn time " + snTime + " " + origTime);
                            int cpNum = mapOfArcLists.get(i).get(j).copyNum;
                            sumOfxz.addTerm(-1 * LARGE_NUMBER, w[i][cpNum][scenarioIndex]);
                            cplex.addLe(sumOfxz, snTime - 1 - origTime).setName("sn7_"+i);

                        }
                    }
                    int endCp = mapOfArcLists.get(i).get(mapOfArcLists.get(i).size()-1).copyNum;
                    sumOfwzEnd.addTerm(1, w[i][endCp][scenarioIndex]);

                    // planned copies

                    sumOfwzEndPlanned.addTerm(1, w[i][endCp][scenarioIndex]);
                }
                sumOfwzEnd.addTerm(1, z[i][scenarioIndex]);
                cplex.addEq(sumOfwzEnd, 1).setName("wz7end_"+i);
                sumOfwzEndPlanned.addTerm(1, z_planned[i][scenarioIndex]);
                cplex.addEq(sumOfwzEndPlanned, 1).setName("wzplanned7_"+i);
            }
        }

        ///Read from file and create lists: nodenumber list, connection arc list for each NWa
        try {
            fp = new FileReader(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name") +
                    File.separator + "connectionArcs" + File.separator + "connection_arcs_" + scenarioIndex + ".txt");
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

        List<IloNumVar> iloNumVarList = new ArrayList<>();
        //2nd constraint : updated (5/20/2015) - flow conservation
        logger.info("Creating second constraints");
        while (true && !connection_file_empty) {
            String[] temp = null;
            if (line != null) {
                temp = line.trim().split(",");
            }
            //counter is index of NWA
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
                nodesList = nwa.getNodeList();
                Map nodeToIncomingArcMap = nodeToIncomingArc(connectionArcList);
                Map nodeToOutgoingArcMap = nodeToOutgoingArc(connectionArcList);
                for (Node node : nodesList) { //and going through for each node
                    IloLinearNumExpr sumOfyx = cplex.linearNumExpr();
                    //index 1 and index 2 are ground arc numbers to/from a node
                    List<Integer> index1 = NetworkUtils.getConnectionArcIndexFromMap(node, nodeToOutgoingArcMap); // node is origin hence outgoing ground arcs
                    List<Integer> index2 = NetworkUtils.getConnectionArcIndexFromMap(node, nodeToIncomingArcMap); // node is destination hence incoming ground arcs
                    logger.trace(" index1 " + index1.size() + " index2 " + index2.size() + " node flag " + node.flagSn
                            + " arc num " + node.arcNumber + " flight tail " + node.nodenum + " loc " + node.loc);
                    //if node is tail then add it to the rhs
                    //if node is head then add it to lhs
                    int index3 = node.arcNumber;
                    int index4 = node.copyNumber;

                    //if start node, only outgoing arcs - move all rhs into lhs except s^n
                    if (node.flagSn == 1) {
                        for (int index : index1) { //outgoing
                            sumOfyx.addTerm(-1, y[index][scenarioIndex]);
                        }
                        /*if((realScenario==0) || (realScenario==2)){
                        IloNumVar sn = cplex.intVar(-1,0);
                        cplex.addEq(sumOfyx,sn);
                        }*/

                        cplex.addEq(sumOfyx, -1).setName("sn"+scenarioIndex+"_"+node.arcNumber);
                    } else if (node.flagSn == 2) { //incoming
                        for (int index : index2) {
                            sumOfyx.addTerm(1, y[index][scenarioIndex]);
                        }


                        /*if((realScenario==1) || (realScenario==2)){
                        IloNumVar dn = cplex.intVar(0,1);
                        cplex.addEq(sumOfyx,dn);
                        }*/
                        if (equationNumber == 6) {
                            cplex.addEq(sumOfyx, 1).setName("dn"+node.arcNumber);
                        }


                    } else if (node.flagSn == 3) {
                        logger.trace("Node number is " + node.nodenum);
                        if (node.flight_tail == 1) {

                            if ((start_time < network.arcs.get(index3).origTimeOfOriginalArc) &&
                                    (network.arcs.get(index3).origTimeOfOriginalArc <= interTime1)) {
                                logger.trace("1.if: x[" + index3 + "][" + index4 + "][" + 0 + "]added to the outgoing org time " +
                                        network.arcs.get(index3).origTimeOfOriginalArc);
                                sumOfyx.addTerm(-1, x[index3][index4][0]);

                            } else if (interTime1 < network.arcs.get(index3).origTimeOfOriginalArc) {
                                logger.trace("2.elseif: x[" + index3 + "][" + index4 + "][" + scenarioIndex + "]added to the outgoing time "
                                        + network.arcs.get(index3).origTimeOfOriginalArc);
                                sumOfyx.addTerm(-1, x[index3][index4][scenarioIndex]);
                            }
                            //new constraints added (december 10 2018) for ground arc and w
                            if ((node.flight_tail == 1) && (equationNumber == 8) && (interTime1 < network.arcs.get(index3).origTimeOfOriginalArc)) {
                                IloLinearNumExpr ywConstraint = cplex.linearNumExpr();
                                for (int index : index2) {
                                    ywConstraint.addTerm(1, y[index][scenarioIndex]);
                                }
                                ywConstraint.addTerm(-1, w[node.arcNumber][node.copyNumber][scenarioIndex]);
                                //ywConstraint.addTerm(-1,w[index3][index4][scenarioIndex]);
                                //cplex.addLe(ywConstraint, 0).setName("yw8_" + node.arcNumber);
                            }
                            if ((node.flight_tail == 1) && (equationNumber == 7) && (interTime1 < network.arcs.get(index3).origTimeOfOriginalArc)) {
                                IloLinearNumExpr yw7Constraint = cplex.linearNumExpr();
                                for (int index : index2) {
                                    yw7Constraint.addTerm(1, y[index][scenarioIndex]);
                                }
                                yw7Constraint.addTerm(-1, w[node.arcNumber][node.copyNumber][scenarioIndex]);
                                //ywConstraint.addTerm(-1,w[index3][index4][scenarioIndex]);
                                //cplex.addLe(yw7Constraint, 0).setName("yw7_" + node.arcNumber);
                            }

                        } else {
                            if ((start_time < network.arcs.get(index3).origTimeOfOriginalArc) &&
                                    (network.arcs.get(index3).origTimeOfOriginalArc <= interTime1)) {
                                logger.trace("3.if: x[" + index3 + "][" + index4 + "][" + 0 + "]added to the incoming");
                                sumOfyx.addTerm(1, x[index3][index4][0]);

                            } else if (interTime1 < network.arcs.get(index3).origTimeOfOriginalArc) {
                                logger.trace("4.elseif: x[" + index3 + "][" + index4 + "][" + scenarioIndex + "]added to the incoming");
                                sumOfyx.addTerm(1, x[index3][index4][scenarioIndex]);
                            }
                        }

                        boolean outgoing = false;
                        for (int index : index1) { //outgoing
                            logger.trace("y[" + index + "] is outgoing connection arc");
                            sumOfyx.addTerm(-1, y[index][scenarioIndex]);
                            outgoing = true;
                        }
                        for (int index : index2) {
                            logger.trace("y[" + index + "] is incoming connection arc");
                            sumOfyx.addTerm(1, y[index][scenarioIndex]);
                        }
                        if ((equationNumber == 7 || equationNumber == 8)) {
                            if (true||!outgoing || node.isEndNode) {
                                IloNumVar ub = cplex.intVar(0, 1);
                                cplex.addEq(sumOfyx, ub).setName("in_out_ub_"+equationNumber+ "_"+node.arcNumber);
                                iloNumVarList.add(ub);
                            } else {
                                cplex.addEq(sumOfyx, 0).setName("in_out"+equationNumber+"_"+node.arcNumber);
                            }
                        } else {
                            cplex.addEq(sumOfyx, 0).setName("in_6_out_"+node.arcNumber);
                        }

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

        File fileToDelete = new File((configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name") +
                File.separator + "connectionArcs" + File.separator + "connection_arcs_" + scenarioIndex + ".txt"));


        if (fileToDelete.delete()) {
            logger.info("deleted connection arc file " + "connection_arcs_" + scenarioIndex + ".txt");
        }

        File fdirToDelete = new File(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name") +
                File.separator + "connectionArcs");

        if (fdirToDelete.delete()) {
            logger.info("deleted connection directory ");
        }

        for (int ii = 0; ii < f; ii++) {
            if (network.counterMap.get(ii) == null) {
                continue;
            }
            double factor = 10000.0;
            double eq8Factor = -1.0;
            if (equationNumber == 6 && (start_time < network.arcs.get(ii).origTimeOfOriginalArc) &&
                    (network.arcs.get(ii).origTimeOfOriginalArc <= interTime1)) { //  t_0< flights <= t_1
                objectiveFunction.addTerm(factor*cost_cancel[ii][scenarioIndex], z[ii][scenarioIndex]);
            } else if (interTime1 < network.arcs.get(ii).origTimeOfOriginalArc) { // flights >t_1
                if (equationNumber == 6) { //6_t
                    objectiveFunction.addTerm(factor*cost_cancel[ii][scenarioIndex], z[ii][scenarioIndex]);
                    for (IloNumVar v1 : iloNumVarList) {
                        // objectiveFunction.addTerm(Integer.parseInt(configMap.get("cancel_cost")), v1);
                    }
                } else if (equationNumber == 8) { //8_t
                    objectiveFunction.addTerm(eq8Factor * (1.0 / totalAveragingScenarios) * cost_cancel[ii][scenarioIndex], z[ii][scenarioIndex]);
                    for (IloNumVar v1 : iloNumVarList) {
                        //objectiveFunction.addTerm(Integer.parseInt(configMap.get("cancel_cost")), v1);
                    }
                } else { //7_t
                    objectiveFunction.addTerm((1.0 / totalAveragingScenarios) * cost_cancel[ii][scenarioIndex], z[ii][scenarioIndex]);
                    for (IloNumVar v1 : iloNumVarList) {
                        //objectiveFunction.addTerm(Integer.parseInt(configMap.get("cancel_cost")), v1);
                    }
                }
            }
            int numCopies = network.counterMap.get(ii);
            for (int j = 0; j < numCopies; j++) {
                if (equationNumber == 6 && (start_time < network.arcs.get(ii).origTimeOfOriginalArc) &&
                        (network.arcs.get(ii).origTimeOfOriginalArc <= interTime1)) { //  t_0< flights <= t_1
                    objectiveFunction.addTerm(factor*(cost_fuel[ii][j][0] + cost_delay[ii][j][0] + cost_swap[ii][j][0]), x[ii][j][0]);

                } else if (interTime1 < network.arcs.get(ii).origTimeOfOriginalArc) { // flights >t_1
                    if (equationNumber == 6) { //6_t
                        objectiveFunction.addTerm( factor* (cost_fuel[ii][j][scenarioIndex] + cost_delay[ii][j][scenarioIndex]
                                + cost_swap[ii][j][scenarioIndex]), x[ii][j][scenarioIndex]);
                    } else if (equationNumber == 8) { //8_t
                        objectiveFunction.addTerm(eq8Factor * (1.0 / totalAveragingScenarios) * (cost_fuel[ii][j][scenarioIndex]
                                + cost_delay[ii][j][scenarioIndex] + cost_swap[ii][j][scenarioIndex]), x[ii][j][scenarioIndex]);
                    } else { //7_t
                        objectiveFunction.addTerm((1.0 / totalAveragingScenarios) * (cost_fuel[ii][j][scenarioIndex]
                                + cost_delay[ii][j][scenarioIndex] + cost_swap[ii][j][scenarioIndex]), x[ii][j][scenarioIndex]);
                    }
                }
            }
        }

    }


    public int solveModel(Map<String, String> configMap, NetworkForDisruptionForAllScenarios network, List<Integer> intertimeList, int numScenario) throws IloException, IOException {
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

        //get the intertimes again
        String listOfInterOne = configMap.get("inter_times");
        String[] listOfInter1 = listOfInterOne.split(",");
        //end of getting inter times

        //final int numScenario = networkMap.size();
        final int f = network.maxOriginalArcNumber + 1;
        Map<String, List<String>> snMap = new HashMap<>();
        int start_time = Integer.parseInt(configMap.get("start_time"));


        logger.info("Going to solve the model now");
        cplex.addMinimize(objectiveFunction);
        long start = System.currentTimeMillis();
        //cplex.exportModel("lpex1.lp");
        logger.info("Total number of columns" + cplex.getNcols());
        logger.info("Total number of rows" + cplex.getNrows());
        //logger.info("Wrote the lp output file");
        //program exits after this
        //exit(1);
        boolean res = cplex.solve();
        long end = System.currentTimeMillis();
        logger.info("Total time taken for solve : " + (end - start) / (1000) + " secs");

        if (res) {
            int index = 0;
            for (int interTime : intertimeList) {
                NetworkForDisruptionForAllScenarios scNet = network;
                if (index > 0) {
                    scNet = scenariosMap.get(index);
                }
                printResults(start_time, interTime, configMap, scNet, numScenario, snMap, f, index);
                index++;
            }
            /*printResults(start_time, Integer.parseInt(listOfInter1[0]), configMap, network, numScenario, snMap, f, 0);
            int index = 1;
            for (String interTime: listOfInter1) {
                printResults(start_time, Integer.parseInt(interTime), configMap, scenariosMap.get(index) , numScenario, snMap, f, index);
                index++;
            }*/

        } else {
            System.out.println("Model not solved " + cplex.getStatus() + cplex.isPrimalFeasible() + cplex.isDualFeasible());
            return -1;
        }
        return 0;
    }

    public void printResults(int start_time, int inter_time, Map<String, String> configMap,
                             NetworkForDisruptionForAllScenarios network, int numScenario,
                             Map<String, List<String>> snMap, int f, int scenarioIndex) throws IloException, IOException {

        File fdir = new File(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name"));
        if (!fdir.exists()) {
            Path path = Paths.get(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name"));
            Files.createDirectories(path);
        }

        File fdir1 = new File(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name") +
                File.separator + "realizedSchedule" + "_" + numScenario + "_" + configMap.get("current_scenario"));
        if (!fdir1.exists()) {
            Path path1 = Paths.get(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name") +
                    File.separator + "realizedSchedule" + "_" + numScenario + "_" + configMap.get("current_scenario"));
            Files.createDirectories(path1);
        }

        File fout2 = new File(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name") +
                File.separator + "realizedSchedule" + "_" + numScenario + "_" + configMap.get("current_scenario") + File.separator + "x_ij_"
                + configMap.get("fleet_type") + "_" + configMap.get("start_time") + "_" + inter_time + "_" + scenarioIndex + ".txt");
        File foutResult = new File(configMap.get("fleet_type") + File.separator + configMap.get("output_dir_name") +
                File.separator + "realizedSchedule" + "_" + numScenario + "_" + configMap.get("current_scenario") + File.separator
                + "realizedSchedule" + "_" + configMap.get("start_time") + "_" + inter_time + ".txt");
        FileOutputStream fos2 = null;
        try {
            fos2 = new FileOutputStream(fout2);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        FileOutputStream fosResult = null;
        try {
            fosResult = new FileOutputStream(foutResult);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        BufferedWriter bwResult = new BufferedWriter(new OutputStreamWriter(fosResult));
        BufferedWriter bw2 = new BufferedWriter(new OutputStreamWriter(fos2));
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
        double sumCurrentTotalCost = 0;
        double FinalTotal = 0;
        int total_cancel = 0;


        for (int forIter = 0; forIter < f; forIter++) {
            int scnIndex = scenarioIndex;
            if (network.counterMap.get(forIter) == null) {
                continue;
            }
            int numCopies = network.counterMap.get(forIter);
            boolean flagSelected = false;
            boolean flagCurrent = false;
            if (start_time < network.arcs.get(forIter).origTimeOfOriginalArc &&
                    network.arcs.get(forIter).origTimeOfOriginalArc <= inter_time) {
                flagCurrent = true;
                scnIndex = 0;
            }
            for (int j = 0; j < numCopies; j++) {
                /*if ( scenarioIndex == 1 && (forIter == 1 || forIter == 2) &&
                        (network.arcs.get(forIter).origTimeOfOriginalArc > inter_time)) {
                    System.out.println("w " + (forIter + 1)
                            + " " + j + " " + cplex.getValue(w[forIter][j][scenarioIndex]));

                }*/

                /*if (scenario == 4 && (forIter == 1 || forIter == 2) &&
                        (network.arcs.get(forIter).origTimeOfOriginalArc > inter_time)) {
                    System.out.println("w_planned " + (forIter + 1)
                            + " " + j + " " + cplex.getValue(w_planned[forIter][j][scenarioIndex]));
                }*/

                /*if (scenario == 4 && (forIter == 1 || forIter == 2) &&
                        (network.arcs.get(forIter).origTimeOfOriginalArc > inter_time)) {
                    System.out.println("z " + (forIter + 1)
                            + " " + cplex.getValue(z[forIter][scenarioIndex]));
                }*/

                /*
                if (scenario == 4 && (forIter == 1 || forIter == 2) &&
                        (network.arcs.get(forIter).origTimeOfOriginalArc > inter_time)) {
                    System.out.println("z_planned " + (forIter + 1)
                            + " " + cplex.getValue(z_planned[forIter][scenarioIndex]));
                }*/

                //double[] finalConst = cplex.getValues(x[forIter][j]);//verify
                //if (finalConst[scenarioIndex] > 0) {
                if (cplex.getValue(x[forIter][j][scnIndex]) > 0) {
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
                        if (container.copyNum == j && container.arc1.originalArcNumber == forIter) {
                            resultArc = container;
                            break;
                        }
                    }
                    //System.out.println("Z["+forIter+"]=" + cplex.getValue(z[forIter][scenarioIndex])+" " + resultArc.arc1.tailNum);

                    //populate snMap here
                    if (flagCurrent) {
                        populateMapForSn(snMap, resultArc.arc1, tailUsed);
                    }

                    if (flagSelected) {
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
            if (flagSelected) {
                bw2.write("  " + "not cancelled: " + cplex.getValue(z[forIter][scnIndex]));
                bw2.write("\n");
                sumCurrentTotalCost = sum_fuel * Double.parseDouble(configMap.get("fuel_weight")) + sum_delay * delay_parameter + sum_swap * swap_parameter;
            } else if (!flagSelected) {
                bw2.write((network.arcs.get(forIter).arcnumber + 1) + " " + network.arcs.get(forIter).tailNum + "  " + "cancelled: " + cplex.getValue(z[forIter][scenarioIndex]));
                bw2.write("\n");
                total_cancel = total_cancel + 1;
                total_cost_cancel = cost_cancel[forIter][scnIndex] * total_cancel;
                //sumCurrentTotalCost = sum_fuel*Double.parseDouble(configMap.get("fuel_weight"))+sum_delay*10+sum_swap*500 + total_cost_cancel;
            }
            FinalTotal = sumCurrentTotalCost + total_cost_cancel;
        }
        bw2.write("---\n");
        bw2.write("total current cost:" + FinalTotal + " " + "total dep delay_long:" + sum_depDelay_long + "  " + "total dep delay_med:" + sum_depDelay_med + "  " + "total dep delay_shrt:" + sum_depDelay_sht + "  "
                + "total arrival delay_long:" + sum_arrDelay_long + " " + "total arrival delay_med:" + sum_arrDelay_med + " " + "total arrival delay_shrt:" + sum_arrDelay_sht + " " + "total fuel burn:"
                + sum_fuel + "  " + "total swap:" + sum_swap + "  " + "total num cancellation:" + total_cancel + " total_ci_change:" + sum_ci_changed
                + " Num longHaul:" + sum_longHaul + " " + "Num medHaul:" + sum_medHaul + " " + "Num shortHaul:" + sum_shortHaul + " " + "sum_delay:" + sum_delay);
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

        File foutSn = new File(configMap.get("input_dir") + configMap.get("input_file_sn") + "_" + inter_time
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
    }

    public double getXValue(int i, int j, int k) throws IloException {
        return cplex.getValue(x[i][j][k]);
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