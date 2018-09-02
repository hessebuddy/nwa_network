package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import org.apache.log4j.Logger;

import java.io.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public class RobustMainForAllScenarios {
    private static Logger logger = Logger.getLogger(RobustMainForAllScenarios.class);


    public Map<String, Map<String,NavigableMap<Integer,Integer>>> readAirportAvailability(String fileLocation){

        Map<String, Map<String,NavigableMap<Integer,Integer>>> fleetAvailableMap = new HashMap<>();

        FileReader fp = null; //local
        try {
            fp = new FileReader(fileLocation);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        BufferedReader br = new BufferedReader(fp);

        try
        {
            //aircraft_type 	airport	start_time 	end_time
            String line1;// = br1.readLine();
            while ((line1  = br.readLine() )   != null) {
                String[] temp = line1.trim().split("\\s*,\\s*");
                String fleetType = temp[0];
                String airport = temp[1];
                String startTime = temp[2];
                String endTime = temp[3];
                Map<String, NavigableMap<Integer, Integer>> insideAirportAvailableMap = fleetAvailableMap.get(fleetType);
                NavigableMap<Integer,Integer> notAvailableRangeMap = null;
                if (insideAirportAvailableMap == null) {
                    insideAirportAvailableMap = new HashMap<>();
                    fleetAvailableMap.put(fleetType, insideAirportAvailableMap);
                } else {
                    notAvailableRangeMap = insideAirportAvailableMap.get(airport);
                    if (notAvailableRangeMap == null) {
                        notAvailableRangeMap = new TreeMap<>();
                        insideAirportAvailableMap.put(airport,notAvailableRangeMap);
                    }
                    else{
                        notAvailableRangeMap.put(Integer.parseInt(startTime), Integer.parseInt(endTime));
                    }
                }

            }

        } catch (IOException e) {
            System.out.println("File opening error " + e);
        }

        return fleetAvailableMap;
    }

    public Map<String, Map<String,NavigableMap<Integer,Integer>>> readFleetCapacity(String fileLocation){
        Map<String, Map<String,NavigableMap<Integer,Integer>>> readFleetCapacityMap = new HashMap<>();

        FileReader fp = null; //local
        try {
            fp = new FileReader(fileLocation);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        BufferedReader br = new BufferedReader(fp);

        try
        {
            String line1;// = br1.readLine();
            while ((line1  = br.readLine() )   != null) {
                String[] temp = line1.trim().split("\\s*,\\s*");
                String fleetType = temp[0];
                String flightNum = temp[1];
                String distanceOne = temp[2];
                String capacity = temp[3];
                Map<String, NavigableMap<Integer, Integer>> insideFleetCapacityMap = readFleetCapacityMap.get(fleetType);
                NavigableMap<Integer,Integer> capacityMap = null;
                if (insideFleetCapacityMap == null) {
                    insideFleetCapacityMap = new HashMap<>();
                    readFleetCapacityMap.put(flightNum, insideFleetCapacityMap);
                } else {
                    capacityMap = insideFleetCapacityMap.get(flightNum);
                    if (capacityMap == null) {
                        capacityMap = new TreeMap<>();
                        insideFleetCapacityMap.put(flightNum,capacityMap);
                    }
                    else{
                        capacityMap.put(Integer.parseInt(distanceOne), Integer.parseInt(capacity));
                    }
                }

            }

        } catch (IOException e) {
            System.out.println("File opening error " + e);
        }
        return readFleetCapacityMap;
    }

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
                config.put("inter_time_2nd", args[3]);
                config.put("end_time", args[4]);

                int max_holding = Integer.parseInt(config.get("max_holdingTime"));
                int intv_holding = Integer.parseInt(config.get("holding_interval"));
                //the maximum we are willing to hold
                NetworkForDisruptionForAllScenarios orgNetwork = new NetworkForDisruptionForAllScenarios(config, 0, max_holding, intv_holding);
                orgNetwork.readTopSortedNetwork();

                //We read in the itinerary here
                //for each line we create the source and demand nodes
                //we generate the itineary by following command
                //        List<List<String>> paths = DFS.runDFS(orgNetwork.tailNWaMap, source, demand);
                //pass this list to allscenarios

                //to check num of connection arcs for each scenario
                FileReader fp_it = null;
                try {
                    fp_it = new FileReader("/Users/janel/git/nwa_network/small_example/itinerary.csv");

                    BufferedReader br_it = new BufferedReader(fp_it);
                    String line;
                    br_it.readLine();// reading first line

                    while ((line = br_it.readLine()) != null) {
                        String splitValues[] = line.trim().split("\\s*,\\s*");
                        String pID = splitValues[0];
                        String src = splitValues[1];
                        String srcT = splitValues[2];
                        String dest = splitValues[3];
                        String destT = splitValues[4];
                        String numPassgr = splitValues[5];

                        Node source = new Node();
                        Node destination = new Node();

                        source.loc = src;
                        source.time = Integer.parseInt(srcT);

                        destination.loc = dest;
                        destination.time = Integer.parseInt(destT);

                        List<List<int[]>> paths = DFS.runDFS(orgNetwork.tailNWaMap, source, destination);
                        orgNetwork.itinerary.put(pID,paths);
                        orgNetwork.itineraryPassenger.put(pID,Integer.parseInt(numPassgr));

                    }
                } catch (IOException e) {
                        logger.info("IO Exception " + e.getMessage());
                    }



                int numOfConnectionArcs0 = orgNetwork.getTotalNumConnArcs();
                logger.info("numConnArcsRobust0=" + numOfConnectionArcs0);

                OptimizationAllScenario optimizationAllScenario = new OptimizationAllScenario(config,
                        orgNetwork);
                optimizationAllScenario.addObjCon(config, orgNetwork, 0);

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

            }
            count = 0;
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
