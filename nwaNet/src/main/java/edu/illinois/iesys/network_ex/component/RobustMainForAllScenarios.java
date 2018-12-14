package edu.illinois.iesys.network_ex.component;

import com.sun.xml.internal.ws.policy.privateutil.PolicyUtils;
import ilog.concert.IloException;
import ilog.cplex.IloCplex;
import org.apache.log4j.Logger;

import java.io.*;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RobustMainForAllScenarios {
    private static Logger logger = Logger.getLogger(RobustMainForAllScenarios.class);

    public static void main(String[] args) throws IOException, IloException {
        boolean flagSolve = true;
        boolean keepRunning = true;
        int maxIteration = 1;
        Map<String, String> config = null;
        int count = 0;
        int globalcount = 0;
        Map<Integer, NetworkForDisruptionForAllScenarios> networkForDisruptionForAllScenariosMap = new HashMap<>();
        Integer globalArcCount = 0; //stores the total arcs across scenarios
        if (args.length > 0) {
            config = parseFile(args[0]);
        }
        Integer initialMaxHolding = Integer.parseInt(config.get("max_holdingTime"));
        Integer initialHoldingTime = Integer.parseInt(config.get("holding_interval"));
        // the count variable goes upto maxIteration -1
        String listOfInterOne = config.get("inter_times");
        String[] listOfInter1 = listOfInterOne.split(",");
        List<Integer> interList = new ArrayList();
        interList.add(Integer.parseInt(listOfInter1[0])); //adding original inter1
        for (int i = 0; i < (Integer.parseInt(config.get("num_scenario")) - 1); i++) {
            for (int j = 0; j < listOfInter1.length; j++) {
                interList.add(Integer.parseInt(listOfInter1[j]));
                System.out.println("Adding " + Integer.parseInt(listOfInter1[j]));
            }
        }

        String listOfInterTwo = config.get("inter_times2");
        String[] listOfInter2 = listOfInterTwo.split(",");
        List<Integer> interList2 = new ArrayList();
        interList2.add(Integer.parseInt(listOfInter2[0])); // adding original inter2
        for (int i = 0; i < (Integer.parseInt(config.get("num_scenario")) - 1); i++) {
            for (int j = 0; j < listOfInter2.length; j++) {
                interList2.add(Integer.parseInt(listOfInter2[j]));
            }
        }
        config.put("max_of_max_holdingTime", new Integer((maxIteration)*initialMaxHolding).toString());

        while (keepRunning && globalcount < 1) {
            while (flagSolve && count < maxIteration) {
                long startall = System.currentTimeMillis();

                config.put("start_time", args[1]);
                config.put("inter_time", args[2]);
                config.put("inter_time_2nd", args[3]);
                config.put("end_time", args[4]);

                int max_holding = Integer.parseInt(config.get("max_holdingTime"));
                int intv_holding = Integer.parseInt(config.get("holding_interval"));
                //the maximum we are willing to hold
                NetworkForDisruptionForAllScenarios orgNetwork = new NetworkForDisruptionForAllScenarios(config, 0, max_holding, intv_holding);
                orgNetwork.readTopSortedNetwork(0, interList, interList2);
                globalArcCount += orgNetwork.totalNumberOfArcsIncludingCopies;

                //to check num of connection arcs for each scenario
                int numOfConnectionArcs0 = orgNetwork.getTotalNumConnArcs();
                logger.info("numConnArcsRobust0=" + numOfConnectionArcs0);
                int newNumScenario = ((Integer.parseInt(config.get("num_scenario")) - 1) * listOfInter1.length) + 1;

                OptimizationAllScenario optimizationAllScenario = new OptimizationAllScenario(config,
                        orgNetwork, newNumScenario,networkForDisruptionForAllScenariosMap);
                optimizationAllScenario.addObjCon(0, config,
                        orgNetwork, 0, interList, interList2, listOfInter2.length);
                //sceanrio as a key and corresponding network as a value
                Map<Integer, NetworkForDisruptionForAllScenarios> networkMap =
                        new HashMap<Integer, NetworkForDisruptionForAllScenarios>();

                NetworkForDisruptionForAllScenarios network1;
                System.out.println("new network size " + newNumScenario);
                for (int i = 1; i < newNumScenario; i++) {
                    int scenario = i;

                    network1 = new NetworkForDisruptionForAllScenarios(config, scenario, max_holding, intv_holding);
                    network1.readTopSortedNetwork((i - 1) / listOfInter1.length + 1, interList, interList2);
                    globalArcCount += orgNetwork.totalNumberOfArcsIncludingCopies;
                    //to check num of connection arcs for each scenario
                    int numOfConnectionArcs = network1.getTotalNumConnArcs();
                    logger.info("numConnArcsRobust=" + numOfConnectionArcs);
                    networkForDisruptionForAllScenariosMap.put(i, network1);
                    long start = System.currentTimeMillis();
                    try {
                        optimizationAllScenario.addObjCon((i - 1) / listOfInter1.length + 1,
                                config, network1, scenario, interList, interList2, listOfInter2.length);
                    } catch (IloException e) {
                        e.printStackTrace();
                    }
                    long end = System.currentTimeMillis();
                    logger.info("Total time to add scenario " + scenario + " : " + (end - start) / (1000) + " secs");

                    // TODO Auto-generated method stub

                }

                try {
                    int solveResult = optimizationAllScenario.solveModel(config, orgNetwork, interList);
                    if (solveResult == 0) {
                        flagSolve = false;
                        keepRunning = false;
                    } else {
                        count = count + 1;
                        Integer newMax = initialMaxHolding * count;
                        config.put("max_holdingTime", newMax.toString());
                        continue;
                        //Integer newIntv = initialHoldingTime * count;
                        //config.put("holding_interval", newIntv.toString());
                    }
                } catch (IloException e) {
                    count = count + 1;
                    Integer newMax = initialMaxHolding * count;
                    config.put("max_holdingTime", newMax.toString());
                    optimizationAllScenario.cplex.end();
                    e.printStackTrace();
                    continue;
                } catch (IOException e) {
                    e.printStackTrace();
                }
                long endall = System.currentTimeMillis();


                //printing results
                File fileout = new File(orgNetwork.configMap.get("fleet_type")+
                        File.separator + orgNetwork.configMap.get("output_dir_name") +File.separator+ "newCosts.csv");
                FileOutputStream fos = null;
                try {
                    fos = new FileOutputStream(fileout);
                } catch (FileNotFoundException e) {
                    e.printStackTrace();
                }
                //write sn
                BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(fos));
                try {
                    for (int i = 1; i < listOfInter1.length + 1; i++) {
                        print_costs_orgNew(orgNetwork, optimizationAllScenario, bw, interList.get(i), interList2.get(i));
                    }
                    for (int sc = 1; sc < newNumScenario; sc++) {
                        //to check num of connection arcs for each scenario
                        print_costsNew(networkForDisruptionForAllScenariosMap.get(sc), optimizationAllScenario,
                                sc, (sc - 1) / listOfInter1.length + 1, interList, interList2, bw);
                        //(newNumScenario - 1) / interList.size()
                        // TODO Auto-generated method stub

                    }
                } catch (IloException e) {
                    e.printStackTrace();
                }
                optimizationAllScenario.cplex.end();
                bw.flush();
                bw.close();

                logger.info("Total time for running the program : " + (endall - startall) / (1000) + " secs");
                logger.info("Total arcs including copies" + globalArcCount);

            }
            count = 0;
            globalcount++;
            config.put("max_holdingTime", initialHoldingTime.toString());
            config.put("removeTail", "true");
        }
    }

    public static void print_costs_orgNew(NetworkForDisruptionForAllScenarios network,
                                          OptimizationAllScenario optimizationAllScenario,
                                          BufferedWriter bw, int interTime1, int interTime2) throws IloException, IOException {
        final int f = network.maxOriginalArcNumber + 1;

        double cost1 = 0.0;
        double cost2 = 0.0;
        double costTotal = 0.0;
        for (int ii = 0; ii < f; ii++) {
            if (network.counterMap.get(ii) == null) {
                continue;
            }
            if ((Integer.parseInt(network.configMap.get("start_time")) < network.arcs.get(ii).origTimeOfOriginalArc) &&
                    (network.arcs.get(ii).origTimeOfOriginalArc) <=76500 ) {
                costTotal += optimizationAllScenario.cost_cancel[ii][0] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][0]);
            }

            if (interTime1 < network.arcs.get(ii).origTimeOfOriginalArc) {
                cost1 += optimizationAllScenario.cost_cancel[ii][0] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][0]);
            }

            if (interTime2 < network.arcs.get(ii).origTimeOfOriginalArc) {
                cost2 += optimizationAllScenario.cost_cancel[ii][0] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][0]);
            }

            int numCopies = network.counterMap.get(ii);
            for (int j = 0; j < numCopies; j++) {
                if ((Integer.parseInt(network.configMap.get("start_time")) < network.arcs.get(ii).origTimeOfOriginalArc) &&
                        (network.arcs.get(ii).origTimeOfOriginalArc) <=76500 ) {
                    costTotal += (optimizationAllScenario.cost_fuel[ii][j][0]
                            + optimizationAllScenario.cost_delay[ii][j][0]
                            + optimizationAllScenario.cost_swap[ii][j][0])
                            * optimizationAllScenario.getXValue(ii, j, 0);
                    if (false && optimizationAllScenario.getXValue(ii, j, 0) ==1) {
                        System.out.println("is one " + ii + " " + j + " "
                                + optimizationAllScenario.cost_delay[ii][j][0]
                                + " " + optimizationAllScenario.cost_fuel[ii][j][0] + " " + costTotal);
                    }
                }
                if (interTime1 < network.arcs.get(ii).origTimeOfOriginalArc
                        && network.arcs.get(ii).origTimeOfOriginalArc <= interTime1+3600) {
                    cost1 += (optimizationAllScenario.cost_fuel[ii][j][0]
                            + optimizationAllScenario.cost_delay[ii][j][0]
                            + optimizationAllScenario.cost_swap[ii][j][0])
                            * optimizationAllScenario.getXValue(ii, j, 0);
                }
                if (interTime2 < network.arcs.get(ii).origTimeOfOriginalArc) {
                    cost2 += (optimizationAllScenario.cost_fuel[ii][j][0]
                            + optimizationAllScenario.cost_delay[ii][j][0]
                            + optimizationAllScenario.cost_swap[ii][j][0])
                            * optimizationAllScenario.getXValue(ii, j, 0);
                }
            }
        }
        bw.write("For scenario 0 "
                + ",["+ Integer.parseInt(network.configMap.get("start_time")) +"-"+ "76500"
                + "]," + costTotal +  ",["+ interTime1 +"-"+ (interTime1+3600)
                + "]," + cost1 + ",["+ interTime2 +"-"+ network.configMap.get("end_time")
                + "]," + cost2);
        bw.write("\n");

    }

    
    public static void print_costs_org(NetworkForDisruptionForAllScenarios network,
                                       OptimizationAllScenario optimizationAllScenario,
                                       BufferedWriter bw, int interTime1, int interTime2) throws IloException, IOException {
        final int f = network.maxOriginalArcNumber + 1;

        double cost1 = 0.0;
        double cost2 = 0.0;
        double costTotal = 0.0;
        for (int ii = 0; ii < f; ii++) {
            if (network.counterMap.get(ii) == null) {
                continue;
            }
            if (Integer.parseInt(network.configMap.get("start_time")) < network.arcs.get(ii).origTimeOfOriginalArc) {
                costTotal += optimizationAllScenario.cost_cancel[ii][0] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][0]);
            }

            if (interTime1 < network.arcs.get(ii).origTimeOfOriginalArc) {
                cost1 += optimizationAllScenario.cost_cancel[ii][0] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][0]);
            }

            if (interTime2 < network.arcs.get(ii).origTimeOfOriginalArc) {
                cost2 += optimizationAllScenario.cost_cancel[ii][0] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][0]);
            }

            int numCopies = network.counterMap.get(ii);
            for (int j = 0; j < numCopies; j++) {
                if (Integer.parseInt(network.configMap.get("start_time")) < network.arcs.get(ii).origTimeOfOriginalArc) {
                    costTotal += (optimizationAllScenario.cost_fuel[ii][j][0]
                            + optimizationAllScenario.cost_delay[ii][j][0]
                            + optimizationAllScenario.cost_swap[ii][j][0])
                            * optimizationAllScenario.getXValue(ii, j, 0);
                }
                if (interTime1 < network.arcs.get(ii).origTimeOfOriginalArc) {
                    cost1 += (optimizationAllScenario.cost_fuel[ii][j][0]
                            + optimizationAllScenario.cost_delay[ii][j][0]
                            + optimizationAllScenario.cost_swap[ii][j][0])
                            * optimizationAllScenario.getXValue(ii, j, 0);
                }
                if (interTime2 < network.arcs.get(ii).origTimeOfOriginalArc) {
                    cost2 += (optimizationAllScenario.cost_fuel[ii][j][0]
                            + optimizationAllScenario.cost_delay[ii][j][0]
                            + optimizationAllScenario.cost_swap[ii][j][0])
                            * optimizationAllScenario.getXValue(ii, j, 0);
                }
            }
        }
        bw.write("For scenario 0 "
                + ",["+ network.configMap.get("start_time") +"-"+ network.configMap.get("end_time")
                + "]," + costTotal +  ",["+ interTime1 +"-"+ network.configMap.get("end_time")
                + "]," + cost1 + ",["+ interTime2 +"-"+ network.configMap.get("end_time")
                + "]," + cost2);
        bw.write("\n");

    }

    public static void print_costs(NetworkForDisruptionForAllScenarios network,
                                   OptimizationAllScenario optimizationAllScenario,
                                   int scenarioIndex,
                                   int realSc, List<Integer> inter1, List<Integer> inter2, BufferedWriter bw)
            throws IloException, IOException {
        final int f = network.maxOriginalArcNumber + 1;

        double cost = 0.0;
        double costTotal = 0.0;
        for (int ii = 0; ii < f; ii++) {
            if (network.counterMap.get(ii) == null) {
                continue;
            }
            if (inter1.get(scenarioIndex) < network.arcs.get(ii).origTimeOfOriginalArc) {
                costTotal += optimizationAllScenario.cost_cancel[ii][scenarioIndex] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][scenarioIndex]);
            }

            if ((inter2.get(scenarioIndex) < network.arcs.get(ii).origTimeOfOriginalArc)) {
                cost += optimizationAllScenario.cost_cancel[ii][scenarioIndex] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][scenarioIndex]);
            }

            int numCopies = network.counterMap.get(ii);
            for (int j = 0; j < numCopies; j++) {
                if (inter1.get(scenarioIndex) < network.arcs.get(ii).origTimeOfOriginalArc) {
                    costTotal += (optimizationAllScenario.cost_fuel[ii][j][scenarioIndex]
                            + optimizationAllScenario.cost_delay[ii][j][scenarioIndex]
                            + optimizationAllScenario.cost_swap[ii][j][scenarioIndex])
                            * optimizationAllScenario.getXValue(ii, j, scenarioIndex);
                }
                if (inter2.get(scenarioIndex) < network.arcs.get(ii).origTimeOfOriginalArc) {
                    cost += (optimizationAllScenario.cost_fuel[ii][j][scenarioIndex]
                            + optimizationAllScenario.cost_delay[ii][j][scenarioIndex]
                            + optimizationAllScenario.cost_swap[ii][j][scenarioIndex])
                            * optimizationAllScenario.getXValue(ii, j, scenarioIndex);
                }
            }
        }

        bw.write("For scenario "
                + realSc + ",["+ inter1.get(scenarioIndex) +"-"+ network.configMap.get("end_time")
                + "]," + costTotal + ",["+ inter2.get(scenarioIndex) +"-"+ network.configMap.get("end_time")
                + "]," + cost);
        bw.write("\n");

    }

    public static void print_costsNew(NetworkForDisruptionForAllScenarios network,
                                      OptimizationAllScenario optimizationAllScenario,
                                      int scenarioIndex,
                                      int realSc, List<Integer> inter1, List<Integer> inter2, BufferedWriter bw)
            throws IloException, IOException {
        final int f = network.maxOriginalArcNumber + 1;

        double cost = 0.0;
        double costTotal = 0.0;
        for (int ii = 0; ii < f; ii++) {
            if (network.counterMap.get(ii) == null) {
                continue;
            }
            if (inter1.get(scenarioIndex) < network.arcs.get(ii).origTimeOfOriginalArc) {
                costTotal += optimizationAllScenario.cost_cancel[ii][scenarioIndex] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][scenarioIndex]);
                if (optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][scenarioIndex]) ==1) {
                    System.out.println("cancelled " + ii);
                }
            }

            if ((inter1.get(scenarioIndex) < network.arcs.get(ii).origTimeOfOriginalArc) &&
                    (network.arcs.get(ii).origTimeOfOriginalArc <= inter1.get(scenarioIndex)+3600)) {
                cost += optimizationAllScenario.cost_cancel[ii][scenarioIndex] *
                        optimizationAllScenario.cplex.getValue(optimizationAllScenario.z[ii][scenarioIndex]);
            }

            int numCopies = network.counterMap.get(ii);
            for (int j = 0; j < numCopies; j++) {
                if (inter1.get(scenarioIndex) < network.arcs.get(ii).origTimeOfOriginalArc) {
                    costTotal += (optimizationAllScenario.cost_fuel[ii][j][scenarioIndex]
                            + optimizationAllScenario.cost_delay[ii][j][scenarioIndex]
                            + optimizationAllScenario.cost_swap[ii][j][scenarioIndex])
                            * optimizationAllScenario.getXValue(ii, j, scenarioIndex);
                    if (false && optimizationAllScenario.getXValue(ii, j, scenarioIndex) ==1) {
                        System.out.println("is one " + ii + " " + j + " "
                                + optimizationAllScenario.cost_delay[ii][j][scenarioIndex]
                                + " " + optimizationAllScenario.cost_fuel[ii][j][0] + " " + costTotal);
                    }
                }
                if ((inter1.get(scenarioIndex) < network.arcs.get(ii).origTimeOfOriginalArc) &&
                        (network.arcs.get(ii).origTimeOfOriginalArc <= inter1.get(scenarioIndex)+3600)) {
                    cost += (optimizationAllScenario.cost_fuel[ii][j][scenarioIndex]
                            + optimizationAllScenario.cost_delay[ii][j][scenarioIndex]
                            + optimizationAllScenario.cost_swap[ii][j][scenarioIndex])
                            * optimizationAllScenario.getXValue(ii, j, scenarioIndex);
                }
            }
        }

        bw.write("For scenario "
                + realSc + ",["+ inter1.get(scenarioIndex) +"-"+ network.configMap.get("end_time")
                + "]," + costTotal + ",["+ inter1.get(scenarioIndex) +"-"+ (inter1.get(scenarioIndex)+3600)
                + "]," + cost);
        bw.write("\n");

    }


    public static Map<String, String> parseFile(String fileLocation) {
        Map<String, String> mapOfConfig = new HashMap<String, String>();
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

        try {
            String line1;// = br1.readLine();
            while ((line1 = br.readLine()) != null) {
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