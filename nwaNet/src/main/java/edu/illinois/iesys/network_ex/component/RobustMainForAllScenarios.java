package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import org.apache.log4j.Logger;

import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RobustMainForAllScenarios {
    private static Logger logger = Logger.getLogger(RobustMainForAllScenarios.class);
    private static Object lock1 = new Object();
    public static void main(String[] args) throws IOException, IloException {
        Map<String, String> config = null;
        if (args.length > 0) {
            config = parseFile(args[0]);
        }
        long start = System.currentTimeMillis();
        config.put("start_time", args[1]);
        config.put("inter_time", args[2]);
        config.put("end_time",args[3]);

        NetworkForDisruptionForAllScenarios orgNetwork = new NetworkForDisruptionForAllScenarios(config, 0);
        orgNetwork.readTopSortedNetwork();

        OptimizationAllScenario optimizationAllScenario = new OptimizationAllScenario(config,
                orgNetwork,Integer.parseInt(config.get("num_scenario")));
        optimizationAllScenario.addObjCon(config, orgNetwork, 0);
        //sceanrio as a key and corresponding network as a value
        Map<Integer, NetworkForDisruptionForAllScenarios> networkMap =
                new HashMap<Integer, NetworkForDisruptionForAllScenarios>();

        ExecutorService executor = Executors.newFixedThreadPool(16);
        //Do each one in a parallel thread
        for (int i=1;i< Integer.parseInt(config.get("num_scenario"));i++) {
            int scenario = i;
            NetworkThread networkThread = new NetworkThread(scenario, config, optimizationAllScenario);
            executor.execute(networkThread);
        }

        executor.shutdown();
        while (!executor.isTerminated()) {
            //wait till all threads finish
        }

        printDelays(networkMap);

        try {
            optimizationAllScenario.solveModel(config, orgNetwork);
        } catch (IloException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }

        long end = System.currentTimeMillis();
        logger.info("Total time for program : " + (end - start) / (1000) + " secs");

    }

    public static class NetworkThread implements Runnable {
        private int scenario;
        private Map config;
        private OptimizationAllScenario optimizationAllScenario;

        NetworkThread(int scenario, Map inputConfig, OptimizationAllScenario op){
            this.scenario = scenario;
            this.config = inputConfig;
            this.optimizationAllScenario = op;
            System.out.println("Creating " +  scenario + " network thread" );
        }
        @Override
        public void run() {
            System.out.println("Running " +  scenario + " network thread");
            NetworkForDisruptionForAllScenarios network1;
            network1 = new NetworkForDisruptionForAllScenarios(config, scenario);

            try {
                network1.readTopSortedNetwork();
            } catch (IOException e) {
                e.printStackTrace();
            }
            long start = System.currentTimeMillis();
            try {
                synchronized (RobustMainForAllScenarios.lock1) {
                    optimizationAllScenario.addObjCon(config, network1, scenario);
                }
            } catch (IloException e) {
                e.printStackTrace();
            } catch (IOException e) {
                e.printStackTrace();
            }
            long end = System.currentTimeMillis();
            logger.info("Total time to add scenario " + scenario + " : "+ (end - start) / (1000) + " secs");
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