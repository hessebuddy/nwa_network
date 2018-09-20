package edu.illinois.iesys.network_ex.component;

import org.apache.log4j.Logger;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

class itineraryDetails{
    int firstArc;
    int secondArc;
    int numberOfPassengersInOriginalIt;
    int originalIndex;
    List<List<int[]>> paths; // (1) int[]: original arc number , copy number; (2) List of (1) means a itinerary;
    // (3) List of (2) means all possible such (2)

    public itineraryDetails(int first, int second, int numP,List<List<int[]>> pathsInput) {
        firstArc = first; //arc1
        secondArc = second; //arc2
        numberOfPassengersInOriginalIt = numP;
        this.paths = pathsInput; //list of r including p
        for (int i = 0; i < paths.size(); i++) {
            if (secondArc == -1 && paths.get(i).get(0)[0] == firstArc && paths.get(i).get(0)[0] == 0) {
                originalIndex = i;
            } else if ( paths.get(i).get(0)[0] == firstArc && paths.get(i).get(0)[0] == 0
                    &&  paths.get(i).get(1)[0] == secondArc && paths.get(i).get(1)[0] == 0) {
                originalIndex = i;
            }
        }
    }
}

public class NetworkForDisruptionForAllScenarios {
    private static Logger logger = Logger.getLogger(NetworkForDisruptionForAllScenarios.class);
    private int totalNumConnArcs;
    int number_of_flightlegs;
    int leg_count;
    int maxCopyNum;
    boolean readNewCiFile = false;
    List<TopNetworkArc> arcs;
    int max_window;
    int interv;
    int scenario = 0; // which scenario to run
    Map<String, SortedSet<Integer>> ciMap; //map for Cost Index with different origin + destination + aircraft type
    Map<String, List<Integer>> fpMap; // map for flight plan including fuel burn and flight time
    Map<String,List<TopNetworkArc>> typeFlightMap; //map for flight legs : key is aircraft type and value is list of original arcs(flight legs)
    Map<String, SortedSet<String>> typeTailMap; // map for tail number: key is aircraft type and value is set of tail number
    Map<String, NWa> tailNWaMap; // key is tail number and values is NWa
    Map<Integer, Integer> counterMap; //store counter for each flight leg
    Map<Integer, TopConnectionArc> reverseLookupForConnectionArc; //store connection arc reverse lookup
    Map<String, Set<String>> tailNumberCiMap; //map for tail Number and set of  different origin + destination + aircraft type
    Map<String, String> reverseLookUpForTailNumber; //map to get tail number from arc number and copy number
    Map<String, Integer> turnTimeMap; //map to get turn time for each fleet type
    Map<Integer, Integer> indexForArcNumMap; //map between index and original arc number
    Map<String, String> configMap;
    Map<String, TopNetworkArc> dnInputMap;
    List<String> snFileLines;
    Map<String, Integer> flightLegOriginsMap;
    Map<Integer, itineraryDetails > itineraryDetailsMap = new HashMap<>(); // stores itineraryDetails for each original itinerary p
    //thetaDetailsMap the key is flight(arc) number and values is a map . the internal map has key - original itinerary number (p)
    // and value is the position in path (list of r's)
    Map<Integer, Map<Integer, List<Integer>>> thetaDetailsMap = new HashMap<>(); //hashmap for storing theta
    Map<String, Map<String,NavigableMap<Integer,Integer>>> fleetAvailabilityMap;
    Map<String, NavigableMap<Integer,Integer>> airportCapacityMap;
    Map<String, Integer> distanceFleetMap;

    public NetworkForDisruptionForAllScenarios(Map<String, String> config, int scenarioPassed, int maxHolding, int intervalHolding) {
        configMap = config;
        dnInputMap = new HashMap<>();
        flightLegOriginsMap = new HashMap<>();
        indexForArcNumMap = new HashMap<Integer, Integer>();
        counterMap = new HashMap<Integer, Integer>();
        tailNWaMap = new HashMap<String, NWa>();
        ciMap = new HashMap<String, SortedSet<Integer>>();
        tailNumberCiMap = new HashMap<String, Set<String>>();
        fpMap = new HashMap<String, List<Integer>>();
        typeFlightMap = new HashMap<String, List<TopNetworkArc>>();
        typeTailMap = new HashMap<String, SortedSet<String>>();
        reverseLookUpForTailNumber = new HashMap<String, String>();
        turnTimeMap = new HashMap<String, Integer>();
        snFileLines = new ArrayList<>();
        fleetAvailabilityMap = readAirportAvailability(configMap);
        airportCapacityMap = readFleetCapacity(configMap);
        distanceFleetMap = getDistanceFleetMap(configMap);
        scenario = scenarioPassed;
        max_window = maxHolding;
        interv = intervalHolding;

        NWa.connectionArcNumber = 0; //setting to zero every time a new network is created
        NWa.counterForNWa = 0; //setting to zero every time a new network is created
        NWa.nodeNum = 0; //setting to zero every time a new network is created
        turnTimeMap.put("A319", 30);
        turnTimeMap.put("A320", 35);
        turnTimeMap.put("A333", 55);
        turnTimeMap.put("B77L", 55);
        turnTimeMap.put("B737", 30);
        turnTimeMap.put("B738", 35);
        turnTimeMap.put("B739", 35);
        turnTimeMap.put("B744", 70);
        turnTimeMap.put("B752", 40);
        turnTimeMap.put("B753", 40);
        turnTimeMap.put("B763", 45);
        turnTimeMap.put("B764", 45);
        turnTimeMap.put("B772", 55);
        turnTimeMap.put("MD88", 35);
        turnTimeMap.put("MD90", 35);

    }

    public int getTotalNumConnArcs() {
        return totalNumConnArcs;
    }

    public void setTotalNumConnArcs(int totalNumConnArcs) {
        this.totalNumConnArcs = totalNumConnArcs;
    }



    /**
     * Run the DFS and get all the alternate paths for all itinerary
     */

    public void loadItinerary() {
        //We read in the itinerary here
        //for each line we create the source and demand nodes
        //we generate the itineary by following command
        //        List<List<String>> paths = DFS.runDFS(orgNetwork.tailNWaMap, source, demand);
        //pass this list to allscenarios

        //to check num of connection arcs for each scenario
        try {
            FileReader fp_it = new FileReader(configMap.get("input_dir")+"itinerary.csv");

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
                String arc1Str = splitValues[6];
                String arc2Str = splitValues[7]; // If its missing it is "na"
                int arc1 = Integer.parseInt(arc1Str) - 1; //As all arcs start from 0 in the code after reading input
                int arc2 = -1; //arc2 is -1 if there is no arc2
                if (!arc2Str.equals("na")) {
                    arc2 = Integer.parseInt(arc2Str) - 1; //As the original arc number in input file starts at 1
                }

                Node source = new Node();
                Node destination = new Node();
                Random random = new Random();

                source.loc = src;
                source.time = Integer.parseInt(srcT);
                source.arcNumber = random.nextInt();
                source.copyNumber = random.nextInt();

                destination.loc = dest;
                destination.time = Integer.parseInt(destT);
                destination.arcNumber = random.nextInt();
                destination.copyNumber = random.nextInt();
                List<List<int[]>> paths = DFS.runDFS(tailNWaMap, source, destination);
                printPaths(paths);
                logger.info("This is the size of paths for " + src + " dest " + dest + " "+ paths.size());
                itineraryDetailsMap.put(Integer.parseInt(pID) -1, //subtracting one to start from zero
                        new itineraryDetails(arc1, arc2,Integer.parseInt(numPassgr), paths));

                for (List<int[]> pathArcs: paths) {
                    Integer itiNum = Integer.parseInt(pID) -1;
                    for (int j = 0; j < pathArcs.size(); j++) {
                        int[] arc = pathArcs.get(j);
                        Map<Integer, List<Integer>> hashMapForItinerary = thetaDetailsMap.get(arc[0]);
                        if( hashMapForItinerary == null) {
                            logger.info("Adding map for " + arc[0]);
                            hashMapForItinerary = new HashMap();
                            thetaDetailsMap.put(arc[0], hashMapForItinerary);
                        } else {
                            hashMapForItinerary = thetaDetailsMap.get(arc[0]); // Add the path to the set
                        }
                        List<Integer> itiNumIndexList = hashMapForItinerary.get(itiNum);
                        if (itiNumIndexList == null) {
                            itiNumIndexList = new ArrayList<>();
                            hashMapForItinerary.put(itiNum, itiNumIndexList);
                        }
                        itiNumIndexList.add(j);
                    }
                }

            }
        } catch (IOException e) {
            logger.info("IO Exception " + e.getMessage());
        }
    }

    public int readTopSortedNetwork() throws IOException {

        FileReader fpSn = null;
        try {
            logger.info("reading for creating sn nodes " + configMap.get("input_dir") +
                    configMap.get("input_file_sn")+"_"+configMap.get("start_time")+configMap.get("input_file_sn_format") );
            fpSn = new FileReader(configMap.get("input_dir") + configMap.get("input_file_sn")+"_"+configMap.get("start_time")
                    +configMap.get("input_file_sn_format") );
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        BufferedReader brSn = new BufferedReader(fpSn);
        try {
            String line1;
            while ((line1  = brSn.readLine() )   != null) {
                snFileLines.add(line1);
            }
        } catch (IOException e) {
            System.out.println("File opening error " + e);
        }

        FileReader fp = null;
        FileReader fp1 = null;

        FileWriter fileWriterForConnectionArcs = null;
        try {
            fp = new FileReader(configMap.get("input_dir")+ configMap.get("input_file_sch"));
            fp1 = new FileReader(configMap.get("input_dir")+configMap.get("input_file_fp"));
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }

        File fdirC = new File(configMap.get("fleet_type")+ File.separator + configMap.get("output_dir_name")+
                File.separator + "connectionArcs");
        if (!fdirC.exists()) {
            Path pathC = Paths.get(configMap.get("fleet_type")+ File.separator + configMap.get("output_dir_name")+
                    File.separator + "connectionArcs");
            Files.createDirectories(pathC);
        }

        try {
            fileWriterForConnectionArcs = new FileWriter( configMap.get("fleet_type")+ File.separator + configMap.get("output_dir_name") +
                    File.separator + "connectionArcs" +File.separator+"connection_arcs_"+scenario+".txt");
        } catch (IOException e) {
            e.printStackTrace();
        }

        BufferedReader br = new BufferedReader(fp);
        BufferedReader br1 = new BufferedReader(fp1);

        //read flight plan data
        Pattern p = Pattern.compile("(number_of_flightlegs = )(\\d+)");

        try {
            String line = br.readLine();
            Matcher m = p.matcher(line);
            m.find();

            String line1;// = br1.readLine();
            while ((line1  = br1.readLine() )   != null) {
                String[] temp = line1.trim().split("\\s*,\\s*");
                String[] parts = temp[0].split("_"); //the first column contains string split by '_'

                String ciKey = parts[0] + parts[1] + parts[2]; //origin + destination + fleet type
                String fpKey = parts[0] + parts[1] + parts[2] + "CI"+parts[3]; //origin + destination + fleet type + cost index
                Integer ciVal = Integer.parseInt(temp[1]);

                Integer fuelBurn = Integer.parseInt(temp[13]); //fuel burn
                Integer flightTime = Integer.parseInt(temp[14]); // flight time

                // created set of ciValues for each flight leg
                SortedSet<Integer> a = ciMap.get(ciKey);
                if (a == null) {
                    SortedSet<Integer> b = new TreeSet<Integer>();
                    b.add(ciVal);
                    ciMap.put(ciKey, b);
                } else {
                    a.add(ciVal);
                }

                List<Integer> fuelBurnFlightTime=fpMap.get(fpKey);
                if(fuelBurnFlightTime == null){
                    List<Integer> fuelBurnFlightTimeNew = new ArrayList<Integer>();
                    fuelBurnFlightTimeNew.add(fuelBurn);
                    fuelBurnFlightTimeNew.add(flightTime);
                    fpMap.put(fpKey, fuelBurnFlightTimeNew);
                }
            }

            readNewCiFile = false;
            if(configMap.get("fleet_type").equals("TypeA320")) {
                readNewCiFile = true;
                ciMap = NetworkUtils.getCiMap(configMap);
                fpMap = NetworkUtils.getFPMap(configMap);

            }
            /**
             * if we do not want to do twisting
             * turn the flag to false it will clear the hashmap and therefore no twisting
             * will happen
             */
            if (configMap.get("do_twisting") == null) {
                throw new RuntimeException();
            }
            if (Boolean.parseBoolean(configMap.get("do_twisting")) == false ) {
                ciMap.clear();
            }

            // default CI value is set to 30 and we remove 30 in the list of CI
            for(Map.Entry <String, SortedSet<Integer>> entry:ciMap.entrySet()) {
                boolean jane = entry.getValue().remove(30);
                if(jane==false){
                    throw new RuntimeException("ciKey 30 is missing:" + entry.getKey());
                }
            }
        } catch (IOException e) {
            System.out.println("File opening error " + e);
        }

        arcs = new ArrayList<TopNetworkArc>();
        reverseLookupForConnectionArc = new HashMap<Integer, TopConnectionArc>();

        ArrayList<Integer> timeList = new ArrayList();
        for(int t=6; t<24; t++ ) {
            for( int m=1;m<5 ; m++){
                timeList.add(t*3600 + m*15*60);
            }

        }

        // read flight schedule input
        /*
         * This loop is used to populate the variables of the arcs nodes and
         * flight legs 1 4 203 MSY 253 IAH 985 1095 1
         */
        try {
            String line;
            while ((line = br.readLine()) != null){
                String splitValues[] = line.trim().split("\\s*,\\s*");
                TopNetworkFlightLeg f_leg = new TopNetworkFlightLeg();
                f_leg.FlightLinkID = Integer.parseInt(splitValues[0]) - 1; //we want to start from 0 instead of one
                f_leg.f_num = Integer.parseInt(splitValues[1]);
                f_leg.org_num = Integer.parseInt(splitValues[2]);
                f_leg.org = splitValues[3];
                f_leg.des_num = Integer.parseInt(splitValues[4]);
                f_leg.des = splitValues[5];
                f_leg.dept_t = Integer.parseInt(splitValues[6]); //relative time in seconds
                f_leg.arrv_t = Integer.parseInt(splitValues[7]); //relative time in seconds
                f_leg.day = Integer.parseInt(splitValues[8]);
                f_leg.aircraft = splitValues[9]; //aircraft type
                String tailNum = splitValues[10]; //tail number
                f_leg.tail_num = tailNum; //tail number
                f_leg.isOriginOfTimeNet = Integer.parseInt(splitValues[11]); // does it belong to the origin of time space network
                f_leg.isDestinationOfTImeNet = Integer.parseInt(splitValues[12]); // does it belong to the destination of time space network
                f_leg.flightTime = Double.parseDouble(splitValues[13]); // flight time in minutes
                f_leg.delay1=0;
                f_leg.distance = Integer.parseInt(splitValues[15]); // flight distance in miles

                logger.debug(" line:"+line);
                int delay_idx = timeList.get(0);

                logger.debug("delay:" +f_leg.delay1);

                if (tailNumberCiMap.get(tailNum) == null) {
                    Set<String> setOfCIOrgDest = new HashSet<String>();
                    setOfCIOrgDest.add(f_leg.org + f_leg.des + f_leg.aircraft);
                    tailNumberCiMap.put(tailNum, setOfCIOrgDest);
                } else {
                    tailNumberCiMap.get(tailNum).add(f_leg.org + f_leg.des + f_leg.aircraft);
                }

                //turn time calculation
                Integer turnTime = turnTimeMap.get(splitValues[9]); //in minutes
                Integer turnTimeFromInput = Integer.parseInt(splitValues[14]);//reading extra col for BTS delay
                if (turnTimeFromInput < turnTime * 60) {
                    f_leg.arrv_t = f_leg.arrv_t + turnTimeFromInput; //in seconds
                } else {
                    f_leg.arrv_t = f_leg.arrv_t + turnTime * 60; //in seconds
                }


                TopNetworkArc tempArc = new TopNetworkArc();

                if ((Integer.parseInt(configMap.get("start_time"))< f_leg.dept_t) && (f_leg.dept_t<= Integer.parseInt(configMap.get("end_time"))) ) {
                    boolean created = NetworkUtils.copyFlightLeg(f_leg, tempArc, fpMap, number_of_flightlegs);
                    indexForArcNumMap.put(tempArc.arcnumber, number_of_flightlegs);
                    number_of_flightlegs++; // increase the flight leg count that will increment the index of the arc
                    arcs.add(tempArc); //add to the list
                    // get the dn map
                    NetworkUtils.populateMapForDnInput(dnInputMap, tempArc);
                    // add the origin node to the hashset
                    flightLegOriginsMap.put(tempArc.tailNum + ":" + tempArc.orig_ASQP, tempArc.orig_time);
                    logger.debug(tempArc.tailNum + " " + tempArc.orig_ASQP);
                    logger.debug(dnInputMap.get(tempArc.tailNum).dest_time+" "+dnInputMap.get(tempArc.tailNum).dest_ASQP);

                    leg_count = leg_count + 1;
                }

            }
        } catch (IOException e) {
            logger.info("IO Exception " + e.getMessage());
        }

        for(Map.Entry <String, SortedSet<Integer>> entry:ciMap.entrySet()) {
            String entryKey = entry.getKey();
            logger.debug("CI Here " + entryKey + " " + entry.getValue());
        }

        for(Map.Entry <String, List<Integer>> entry:fpMap.entrySet()) {
            String entryKey = entry.getKey();
            logger.debug("FP Here " + entryKey + " "  + entry.getValue());
        }

        // typeFlightMap get values from list of original arcs
        for(TopNetworkArc f:arcs) {
            List<TopNetworkArc> arcs0=typeFlightMap.get(f.airType);
            if(arcs0 == null){
                List<TopNetworkArc> arcs1=new ArrayList<TopNetworkArc>();
                arcs1.add(f);
                typeFlightMap.put(f.airType,arcs1);
            } else {
                arcs0.add(f);
            }
        }

        for(TopNetworkArc f:arcs) {
            logger.debug("arcs Here: " + f.originalArcNumber);
        }

        // typeTailMap get values from list of original arcs
        for(TopNetworkArc f:arcs) {
            SortedSet<String> t0=typeTailMap.get(f.airType);
            if(t0 == null){
                SortedSet<String> t1=new TreeSet<String>();
                t1.add(f.tailNum);
                typeTailMap.put(f.airType,t1);
            } else {
                t0.add(f.tailNum);
            }
        }


        //initialize of copy number in counterMap
        for(TopNetworkArc f:arcs) {
            counterMap.put(f.index, 0);
        }


        for(String type:typeTailMap.keySet()) { //for each aircraft type
            Set<String> tailSet = typeTailMap.get(type); //get the set of tailnumbers for this aircraft type
            List<TopNetworkArc> topNetworkArcList = typeFlightMap.get(type); //get the list of arcs for this aircraft type

            //create new arcs of copies
            NetworkUtils.createNewArcs(topNetworkArcList, max_window, interv, ciMap, fpMap);
            for(String tail:tailSet) {
                NWa newNWa = new NWa(tail, topNetworkArcList , flightLegOriginsMap, ciMap, fpMap,
                        counterMap,fileWriterForConnectionArcs, new ArrayList<TopNetworkArc>(dnInputMap.values()),
                        snFileLines, configMap);
                tailNWaMap.put(tail, newNWa);
            }
        }
        try {
            fileWriterForConnectionArcs.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

        this.setTotalNumConnArcs(NWa.connectionArcNumber);

        //populating reverseLookUpForTailNumber Map
        for(Map.Entry <String, NWa> entry:tailNWaMap.entrySet()) {
            NWa nwa = entry.getValue();
            List<TopNetworkArcContainer> topNetworkArcContainerList = nwa.getTopNetworkArcContainerList();
            for(TopNetworkArcContainer topNetworkArcContainer:topNetworkArcContainerList){
                Integer arcNumber = topNetworkArcContainer.arc1.index;
                Integer copyNumber = topNetworkArcContainer.copyNum;
                String keyForReverseLookUp =  arcNumber.toString() + "-" + copyNumber.toString();
                String valueForReverseLookUp = nwa.getTailNumber();
                reverseLookUpForTailNumber.put(keyForReverseLookUp,valueForReverseLookUp);
                //this is storing the arc's copy belongs to which tail number's nwa
            }

        }

        for(Map.Entry<Integer, Integer>entry0:counterMap.entrySet()){
            Integer numOfCopy=entry0.getValue();
            if(maxCopyNum<=numOfCopy)
            {
                maxCopyNum = numOfCopy;
            }
        }

        for(String type:typeTailMap.keySet()) { //for each aircraft type
            String airType = type;
            Set<String> tailSet = typeTailMap.get(type); //get the set of tailnumbers for this aircraft type
            //List<TopNetworkArc> topNetworkArcList = typeFlightMap.get(type); //get the list of arcs for this aircraft type
            if(airType.contains("B752"))
                for(String tail:tailSet) {
                    logger.debug("type: " + airType + " " + tailSet);
                }
        }
        return 1;
    }


    public Map<String, Map<String,NavigableMap<Integer,Integer>>> readAirportAvailability(Map<String,String> configMap){

        Map<String, Map<String,NavigableMap<Integer,Integer>>> fleetAvailableMap = new HashMap<>();

        FileReader fp = null;
        try {

            fp = new FileReader(configMap.get("input_dir")+"fleetNonAvailaiblity.csv"); //local
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }
        BufferedReader br = new BufferedReader(fp);

        try
        {
            //aircraft_type    airport    start_time     end_time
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


    public Map<String, NavigableMap<Integer,Integer>> readFleetCapacity(Map<String,String> configMap){
        Map<String, NavigableMap<Integer,Integer>> readFleetCapacityMap = new HashMap<>();
        FileReader fp = null;
        try {

            fp = new FileReader(configMap.get("input_dir")+"fleetCapacity.csv"); //local
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }
        BufferedReader br = new BufferedReader(fp);
        try
        {
            String line1;// = br1.readLine();
            while ((line1  = br.readLine() )   != null) {
                String[] temp = line1.trim().split("\\s*,\\s*");
                String fleetType = temp[0];
                String distanceOne = temp[1];
                String capacity = temp[2];
                NavigableMap<Integer, Integer> capacityMap = readFleetCapacityMap.get(fleetType);
                if (capacityMap == null) {
                    capacityMap = new TreeMap<>();
                    readFleetCapacityMap.put(fleetType,capacityMap);
                }
                else{
                    capacityMap.put(Integer.parseInt(distanceOne), Integer.parseInt(capacity));
                }
            }

        } catch (IOException e) {
            System.out.println("File opening error " + e);
        }
        return readFleetCapacityMap;
    }


    void printPaths(List<List<int[]> > paths) {
        for (List<int[]> strings : paths) {
            for (int[] s : strings) {
                //String[] parts = s.split("-");
                Integer copyNum = s[1];
                System.out.print( s[0]+"-"+s[1] + " ");
            }
            System.out.println("");
        }
    }

    /**
     *
     * @param configMap
     * @return
     */

    public Map<String, Integer> getDistanceFleetMap(Map<String,String> configMap) {

        Map<String, Integer> distanceFleetMap = new HashMap<>();
        FileReader fp = null;
        try {

            fp = new FileReader(configMap.get("input_dir")+"TypeA320_dis_BTS.csv"); //local
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }
        BufferedReader nbr = new BufferedReader(fp);
        try {
            String line = nbr.readLine();
        } catch (IOException e) {
            e.printStackTrace();
        }
        try {
            String line1 = null;
            while ((line1 = nbr.readLine()) != null) {
                String[] temp = line1.trim().split("\\s*,\\s*");
                String fleetOriginDestinKey = temp[9] +"_" +temp[3] +"_" + temp[5]; //FleetType_origin_destination
                String distance = temp[15];
                Integer a = distanceFleetMap.get(fleetOriginDestinKey);
                if (a == null) {
                    distanceFleetMap.put(fleetOriginDestinKey, Integer.parseInt(distance));
                }
            }
        } catch (Exception e ) {
            e.printStackTrace();
        }
        return distanceFleetMap;
    }




}
