package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import org.apache.log4j.Logger;

import java.io.*;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

public class RobustMainForAllScenarios {
    private static Logger logger = Logger.getLogger(RobustMainForAllScenarios.class);

    public static void main(String[] args) throws IOException, IloException {
        boolean flagSolve = true;
        boolean keepRunning = true;
        int maxIteration = 4;
        Map<String, String> config = null;
        int count = 0;
        int globalcount = 0;
        Integer globalArcCount = 0; // stores the total arcs across sceanrios

        if (args.length > 0) {
            config = parseFile(args[0]);
        }
        Integer initialMaxHolding = Integer.parseInt(config.get("max_holdingTime"));
        Integer initialHoldingTime = Integer.parseInt(config.get("holding_interval"));
        // the count variable goes upto maxIteration -1
        config.put("max_of_max_holdingTime", new Integer((maxIteration-1)*initialMaxHolding).toString());

        System.out.println("max of max:" + Integer.parseInt(config.get("max_of_max_holdingTime")));
        while(keepRunning && globalcount <2) {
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
                orgNetwork.readTopSortedNetwork();
                globalArcCount+=orgNetwork.totalNumberOfArcsIncludingCopies;

                //to check num of connection arcs for each scenario
                int numOfConnectionArcs0 = orgNetwork.getTotalNumConnArcs();
                logger.info("numConnArcsRobust0=" + numOfConnectionArcs0);

                OptimizationAllScenario optimizationAllScenario = new OptimizationAllScenario(config,
                        orgNetwork, Integer.parseInt(config.get("num_scenario")));
                optimizationAllScenario.addObjCon(config, orgNetwork, 0);
                //sceanrio as a key and corresponding network as a value
                Map<Integer, NetworkForDisruptionForAllScenarios> networkMap =
                        new HashMap<Integer, NetworkForDisruptionForAllScenarios>();

                NetworkForDisruptionForAllScenarios network1;
                for (int i = 1; i < Integer.parseInt(config.get("num_scenario")); i++) {
                    int scenario = i;

                    network1 = new NetworkForDisruptionForAllScenarios(config, scenario, max_holding, intv_holding);
                    network1.readTopSortedNetwork();
                    globalArcCount+=orgNetwork.totalNumberOfArcsIncludingCopies;
                    //to check num of connection arcs for each scenario
                    int numOfConnectionArcs = network1.getTotalNumConnArcs();
                    logger.info("numConnArcsRobust=" + numOfConnectionArcs);

                    long start = System.currentTimeMillis();
                    optimizationAllScenario.addObjCon(config, network1, scenario);
                    long end = System.currentTimeMillis();
                    logger.info("Total time to add scenario " + scenario + " : " + (end - start) / (1000) + " secs");


                    // TODO Auto-generated method stub

                }
                // network creation and solve the model for ominiscient-static
                NetworkForDisruptionForAllScenarios network2 = new NetworkForDisruptionForAllScenarios(config, Integer.parseInt(config.get("num_scenario"))+1, max_holding, intv_holding);
                network2.readTopSortedNetwork();
                globalArcCount+=network2.totalNumberOfArcsIncludingCopies;
                //to check num of connection arcs for each scenario
                int numOfConnectionArcs = network2.getTotalNumConnArcs();
                logger.info("numConnArcsRobust_omni=" + numOfConnectionArcs);
                //optimizationAllScenario.addObjCon(config, network2, Integer.parseInt(config.get("num_scenario"))+1);



                try {
                    int solveResult = optimizationAllScenario.solveModel(config, orgNetwork);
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
                } catch (IloException e) {
                    e.printStackTrace();
                } catch (IOException e) {
                    e.printStackTrace();
                }

                long endall = System.currentTimeMillis();
                logger.info("Total time for running the program : " + (endall - startall) / (1000) + " secs");
                logger.info("Total arcs including copies" + globalArcCount);

            }
            count = 0;
            globalcount++;
            config.put("max_holdingTime", initialHoldingTime.toString());
            config.put("removeTail", "true");
        }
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
