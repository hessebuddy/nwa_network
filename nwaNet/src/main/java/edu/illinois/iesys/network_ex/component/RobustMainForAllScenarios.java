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
        int maxIteration = 6;
        Map<String, String> config = null;
        int count = 0;
        if (args.length > 0) {
            config = parseFile(args[0]);
        }
        int initialMaxHolding = Integer.parseInt(config.get("max_holdingTime"));
        int initialHoldingTime = Integer.parseInt(config.get("holding_interval"));
        config.put("max_of_max_holdingTime", new Integer(maxIteration*initialMaxHolding).toString());

        while(flagSolve && count < maxIteration) {
            long startall = System.currentTimeMillis();

            config.put("start_time", args[1]);
            config.put("inter_time", args[2]);
            config.put("inter_time_2nd", args[3]);
            config.put("end_time", args[4]);
            config.put("rerun", "false");

            int max_holding = Integer.parseInt(config.get("max_holdingTime"));
            int intv_holding = Integer.parseInt(config.get("holding_interval"));
            //the maximum we are willing to hold
            NetworkForDisruptionForAllScenarios orgNetwork = new NetworkForDisruptionForAllScenarios(config, 0, max_holding,intv_holding);
            orgNetwork.readTopSortedNetwork();
            if (config.get("rerun").equals("true")) {
                count++;
                Integer newMax = initialMaxHolding*count;
                config.put("max_holdingTime", newMax.toString());
                Integer newIntv = initialHoldingTime*count;
                config.put("holding_interval", newIntv.toString());
                continue;
            }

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
                //to check num of connection arcs for each scenario
                int numOfConnectionArcs = network1.getTotalNumConnArcs();
                logger.info("numConnArcsRobust=" + numOfConnectionArcs);

                long start = System.currentTimeMillis();
                optimizationAllScenario.addObjCon(config, network1, scenario);
                long end = System.currentTimeMillis();
                logger.info("Total time to add scenario " + scenario + " : " + (end - start) / (1000) + " secs");


                // TODO Auto-generated method stub

            }

            //printDelays(networkMap);

            try {
             int solveResult = optimizationAllScenario.solveModel(config, orgNetwork);
                if(solveResult == 0) {
                    flagSolve = false;
                } else {
                    count = count+1;
                    Integer newMax = initialMaxHolding*count;
                    config.put("max_holdingTime", newMax.toString());
                    Integer newIntv = initialHoldingTime*count;
                    config.put("holding_interval", newIntv.toString());
            }
            } catch (IloException e) {
                e.printStackTrace();
            } catch (IOException e) {
                e.printStackTrace();
            }

            long endall = System.currentTimeMillis();
            logger.info("Total time for running the program : " + (endall - startall) / (1000) + " secs");

        }
    }



    public static void printDelays(Map<Integer, NetworkForDisruptionForAllScenarios> nMap) {
        //open the csv to write

        File fout_delay = new File("scenarioFlightDelay.csv");
        FileOutputStream fos_delay = null;
        try {
            fos_delay = new FileOutputStream(fout_delay);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        BufferedWriter bw_delay = new BufferedWriter(new OutputStreamWriter(fos_delay));

        for (Map.Entry<Integer, NetworkForDisruptionForAllScenarios> entry: nMap.entrySet()) {
            Integer scenario = entry.getKey();
            NetworkForDisruptionForAllScenarios networkForDisruptionForAllScenarios = entry.getValue();
            /*try {
                bw_delay.write(scenario.toString());
            } catch (IOException e) {
                e.printStackTrace();
            }*/
            for(int i = 0; i < networkForDisruptionForAllScenarios.number_of_flightlegs; i++ ) {
                try {

                    bw_delay.write( new Integer (networkForDisruptionForAllScenarios.arcs.get(i).delay).toString());
                    bw_delay.write(",");
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            try {
                bw_delay.write("\n");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        try {
            bw_delay.close();
        } catch (IOException e) {
            e.printStackTrace();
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
