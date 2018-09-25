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


        int count = 0;
        if (args.length > 0) {
            config = parseFile(args[0]);
        }
        Integer initialMaxHolding = Integer.parseInt(config.get("max_holdingTime"));
        Integer initialHoldingTime = Integer.parseInt(config.get("holding_interval"));
        // the count variable goes upto maxIteration -1
        config.put("max_of_max_holdingTime", new Integer((maxIteration-1)*initialMaxHolding).toString());

        System.out.println("max of max:" + Integer.parseInt(config.get("max_of_max_holdingTime")));
        while(keepRunning) {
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
        }
    }

    public static int runModel(Map config, int max_holding, int intv_holding) throws IOException, IloException{
        NetworkForDisruptionForAllScenarios orgNetwork = new NetworkForDisruptionForAllScenarios(config, max_holding, intv_holding);
        orgNetwork.readTopSortedNetwork();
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
