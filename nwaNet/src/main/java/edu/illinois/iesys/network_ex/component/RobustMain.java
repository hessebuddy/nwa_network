/*
package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import ilog.cplex.IloCplex;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class RobustMain {

    public static void main(String[] args) {
        Map<String, String> config = null;
        if (args.length > 0) {
             config = parseFile(args[0]);
        }

        config.put("start_time", args[1]);
        config.put("inter_time", args[2]);
        config.put("end_time",args[3]);

       // if (args.length > 1) {
       //     scenarioFromInput = Integer.parseInt(args[1]);
       // }
        for (int i=1;i<2;i++) {
            int scenario = i;

            //NetworkForDisruptionReducedNWa network1 = new NetworkForDisruptionReducedNWa(scenario);
            NetworkForDisruption network1 = new NetworkForDisruption(config, scenario);
            network1.readTopSortedNetwork();

        // TODO Auto-generated method stub
        //System.out.println("The number of flight legs total is " + network1.number_of_flightlegs);
        // System.out.println("The number of flight legs read is "+ network1.leg_count);
        try {
            edu.illinois.iesys.network_ex.component.OptimizationFromFile.solveModel2(config, network1,scenario);
        } catch (IloException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }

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
*/
