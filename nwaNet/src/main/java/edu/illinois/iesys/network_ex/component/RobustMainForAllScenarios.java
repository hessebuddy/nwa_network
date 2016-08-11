package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;

import java.io.*;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

public class RobustMainForAllScenarios {

    public static void main(String[] args) {
        Map<String, String> config = null;
        if (args.length > 0) {
             config = parseFile(args[0]);
        }

        config.put("start_time", args[1]);
        config.put("inter_time", args[2]);
        config.put("end_time",args[3]);

        //sceanrio as a key and corresponding network as a value
        Map<Integer, NetworkForDisruptionForAllScenarios> networkMap =
                new HashMap<Integer, NetworkForDisruptionForAllScenarios>();

        for (int i=0;i< Integer.parseInt(config.get("num_scenario"));i++) {
            int scenario = i;

            NetworkForDisruptionForAllScenarios network1 = new NetworkForDisruptionForAllScenarios(config, scenario);

            network1.readTopSortedNetwork();


            networkMap.put(scenario, network1);


            // TODO Auto-generated method stub

        }

        printDelays(networkMap);

        try {
            OptimizationFromFileForAllScenarios.solveModel2(config, networkMap);
        } catch (IloException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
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
