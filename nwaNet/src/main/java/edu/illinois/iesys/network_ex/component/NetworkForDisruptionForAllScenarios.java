package edu.illinois.iesys.network_ex.component;

import org.apache.log4j.Logger;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

class ItineraryDetails {
    private static Logger logger = Logger.getLogger(ItineraryDetails.class);
    public static int IMAGINARY_ARCNUM = 1000000;
    int firstArc;
    int secondArc;
    int numberOfPassengersInOriginalIt;
    int originalIndex;
    int orgNumInFile;
    boolean inPast = false;
    int originalArrivalTime = 0;
    List<List<int[]>> paths; // (1) int[]: original arc number , copy number; (2) List of (1) means a itinerary;
    List <Integer> pathDelays;
    // (3) List of (2) means all possible such (2)

    public ItineraryDetails(int orgItNumInFile, int first, int second, int numP,
                            List<List<int[]>> pathsInput, NetworkForDisruptionForAllScenarios network, int orgEndTimeOfItinerary) {
        pathDelays = new ArrayList<>();
        firstArc = first; //arc1
        if (first == -1) {
            inPast = true;
        }
        secondArc = second; //arc2
        orgNumInFile = orgItNumInFile; // the original it number in input file
        originalArrivalTime = orgEndTimeOfItinerary;
        int orgCopyNumFirst = 0;
        int orgCopyNumSecond = 0;
        List<TopNetworkArcContainer> topNetworkArcContainerList = network.tailNWaMap.get(network.tailUsedForFindingPaths).getTopNetworkArcContainerList();
        for (TopNetworkArcContainer topNetworkArcContainer: topNetworkArcContainerList) {
            if (topNetworkArcContainer.arc1.index == firstArc && topNetworkArcContainer.arc1.isOriginal) {
                orgCopyNumFirst = topNetworkArcContainer.arc1.arcnumber;
            }
        }
        if(secondArc != -1) {
            for (TopNetworkArcContainer topNetworkArcContainer: topNetworkArcContainerList) {
                if (topNetworkArcContainer.arc1.index == secondArc && topNetworkArcContainer.arc1.isOriginal) {
                    orgCopyNumSecond = topNetworkArcContainer.arc1.arcnumber;
                }
            }
        }
        numberOfPassengersInOriginalIt = numP;
        this.paths = pathsInput; //list of r including p
        logger.info("creating itinerary for " + firstArc + " " + secondArc + " " + paths.size());

        Set<String> setComp = new HashSet<>();
        Set<String> setOut = new HashSet<>();
        for (int i = 0; i < paths.size(); i++) {
            if (paths.get(i).size() == 2) {
                setComp.add(paths.get(i).get(0)[0] + "-" + paths.get(i).get(1)[0] + "-" + paths.get(i).get(1)[1]);
            }
        }
        String s[] = new String[setComp.size()];
        setComp.toArray(s);
        for (int i = 0; i < setComp.size(); i++) {
            int fst = Integer.parseInt(s[i].split("-")[0]);
            int sec = Integer.parseInt(s[i].split("-")[1]);
            int secArcNum = Integer.parseInt(s[i].split("-")[2]);
            int arrivalFirst = 0;
            int depSecond = 100000000;
            for (TopNetworkArcContainer topNetworkArcContainer: topNetworkArcContainerList) {
                if (topNetworkArcContainer.arc1.index == fst
                        && topNetworkArcContainer.arc1.dest_time > arrivalFirst) {
                    arrivalFirst = topNetworkArcContainer.arc1.dest_time;
                }
                if (topNetworkArcContainer.arc1.index == sec && topNetworkArcContainer.arc1.arcnumber == secArcNum
                        && topNetworkArcContainer.arc1.orig_time < depSecond) {
                    depSecond = topNetworkArcContainer.arc1.orig_time;
                }
            }
            if (arrivalFirst < depSecond){
                // This is a candidate for reducing the number of itineraries
                //System.out.println("A candidate for reducing the copies");
                setOut.add(s[i]);
            }
        }

        // Now we will take these paths where the times do not overlap and merge them into a new path
        //first we remove all the paths that are in the set as they can be merged
        for (int i = 0; i < paths.size(); i++) {
            if (paths.get(i).size() == 1) {
                continue;
            }
            String key = paths.get(i).get(0)[0] + "-" + paths.get(i).get(1)[0] + "-" + paths.get(i).get(1)[1];
            if (setOut.contains(key)) {
                paths.remove(i);
            }
        }

        // Now we add the paths in the set as new paths to the path list
        for (String newPath: setOut) {
            int fst = Integer.parseInt(newPath.split("-")[0]);
            int fstArcNum = IMAGINARY_ARCNUM;
            int sec = Integer.parseInt(newPath.split("-")[1]);
            int secArcNum = Integer.parseInt(newPath.split("-")[2]);
            List<int[]> path = new ArrayList<>();
            int[] temp = new int[2];
            temp[0] = fst;
            temp[1] = fstArcNum;
            path.add(temp);
            temp = new int[2];
            temp[0] = sec;
            temp[1] = secArcNum;
            // set it to original so that it can be found next when assigning orgIndex
            if (sec == secondArc) {
                temp[1] = orgCopyNumSecond;
            }
            path.add(temp);
            paths.add(path);
            network.arcsThatHaveItineraryConsolidation.add(fst);
        }

        boolean orgSet = false;
        for (int i = 0; i < paths.size(); i++) {
            if (paths.get(i).size() == 1 && secondArc == -1 && paths.get(i).get(0)[0] == firstArc && paths.get(i).get(0)[1] == orgCopyNumFirst) {
                originalIndex = i;
                orgSet = true;
            } else if ( paths.get(i).size() == 2 && paths.get(i).get(0)[0] == firstArc && paths.get(i).get(0)[1] == orgCopyNumFirst
                    &&  paths.get(i).get(1)[0] == secondArc && paths.get(i).get(1)[1] == orgCopyNumSecond) {
                originalIndex = i;
                orgSet = true;
            }
        }


        if (!orgSet && firstArc != -1) {
            originalIndex = paths.size();
            List<int[]> pathOrg = new ArrayList<>();
            int[] firstLeg = new int[2];
            firstLeg[0] = firstArc;
            firstLeg[1] = orgCopyNumFirst;
            pathOrg.add(firstLeg);
            if (secondArc != -1) {
                int[] secLeg = new int[2];
                secLeg[0] = secondArc;
                secLeg[1] = orgCopyNumSecond;
                pathOrg.add(secLeg);
            }
            paths.add(pathOrg);
        }

        // Now we calculate the delays add add it to delay list

        int maxD = 0;

        logger.info("Populating path delays");
        for (int i = 0; i < paths.size(); i++) {
            boolean addedPathDelay = false;
            for (TopNetworkArcContainer topNetworkArcContainer: topNetworkArcContainerList) {
                if (paths.get(i).size() == 1) {
                    if (topNetworkArcContainer.arc1.index == paths.get(i).get(0)[0]
                            && topNetworkArcContainer.arc1.arcnumber == paths.get(i).get(0)[1]) {
                        int delay = topNetworkArcContainer.arc1.dest_time - originalArrivalTime;
                        if (delay < 0) {
                            delay = 0;
                        }
                        pathDelays.add(delay);
                        if (delay > maxD) {
                            maxD = delay;
                        }
                        addedPathDelay = true;
                        break;
                    }
                } else { // this itinerary has two legs
                    if (topNetworkArcContainer.arc1.index == paths.get(i).get(1)[0]
                            && topNetworkArcContainer.arc1.arcnumber == paths.get(i).get(1)[1] ) {
                        int delay = topNetworkArcContainer.arc1.dest_time - originalArrivalTime;
                        if (delay < 0) {
                            delay = 0;
                        }
                        //System.out.println(topNetworkArcContainer.arc1.dest_time + " "
                        //+ originalArrivalTime + " des tee");
                        pathDelays.add(delay);
                        if (delay > maxD) {
                            maxD = delay;
                        }
                        addedPathDelay = true;
                        break;
                    }
                }
            }
            if (!addedPathDelay) {
                System.out.println("This not found " + paths.get(i).get(0)[0] + " " + paths.get(i).get(1)[0]);
                throw new RuntimeException();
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
    String passengerHeader = null;
    List<TopNetworkArc> arcs;
    Map<Integer, TopNetworkArc> allArcs;
    Map<Integer, Map<Integer, Integer>> allArcCopyDelays;
    int max_window;
    int interv;
    public static int DELAY_ALLOWED = 3600*2;
    Map<String, SortedSet<Integer>> ciMap; //map for Cost Index with different origin + destination + aircraft type
    Map<String, List<Integer>> fpMap; // map for flight plan including fuel burn and flight time
    Map<String,List<TopNetworkArc>> typeFlightMap; //map for flight legs : key is aircraft type and value is list of original arcs(flight legs)
    Map<String, SortedSet<String>> typeTailMap; // map for tail number: key is aircraft type and value is set of tail number
    Map<String, NWa> tailNWaMap; // key is tail number and values is NWa
    String tailUsedForFindingPaths;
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
    Map<Integer, ItineraryDetails> itineraryDetailsMap = new HashMap<>(); // stores ItineraryDetails for each original itinerary p
    //thetaDetailsMap the key is arc number and values is a map . the internal map has key itinerary number and value the position in path
    Map<String, Map<Integer, List<Integer>>> thetaDetailsMap = new HashMap<>(); //hashmap for storing theta
    Map<String, Map<Integer, List<Integer>>> thetaDetailsMapOnlyArc = new HashMap<>(); //hashmap for storing theta

    Set<Integer> arcsThatHaveItineraryConsolidation = new HashSet<>();

    Map<String, Map<String,NavigableMap<Integer,Integer>>> fleetNonAvailabilityMap;
    Map<String, NavigableMap<Integer,String>> fleetCapacityMap;
    Map<String, NavigableMap<Integer,Double>> fleetReducedCapacity; //stores the reduced capacities

    Map<String, Integer> distanceMap;
    Map<Integer, Integer> itineraryNumberMapping; // maps original itinerary number to the real used one starting at 0
    Map<Integer, Integer> itineraryToBeRealizedCount; // stores the itinearies that are
    // going to get solved (start to inter time) 1 means incomplete 2 means complete
    Map<Integer, Integer> itineraryToBeSolvedCount; // stores the itinearies that are
    // going to get solved (start to end time) 1 means incomplete 2 means complete
    Map<Integer, String> itineraryToBeSolved; // stores the itinearies that are going to be solved in the current run
    Map<Integer, String> itineraryToBeSkipped; // stores itineraries that are not at all considered in the current run
    Map<Integer, Map<Integer, String>> mapOfListOfCopiesWithSameDelayAcrossNWAs;//This is a map that maps the arc copies
    // with same delays across NWAs. This is populated in NWA. key is
    // arc number and value is a map of copies of that
    // have the same arrival delay as keys and the tail of the NWA that copy belongs to as value (j --> k)
    Map<Integer, Set<TopNetworkArc>> mapOfSetofCopiesWithSameDelay;//This is a map that maps the arc copies
    // with same delays across NWAs for each arc index. This is populated in NWA. key is arc index and value
    // is a set of copies of that arc across NWAs. One arc index can i can have multiple arc numbers 'j' (i --> j)
    Map<Integer, Map<Integer, Map<String, TopNetworkArcContainer>>> mapOfAllDelayCopies; // This map is used to get the value of
    //copy num for populating the initial solution.
    boolean passengerFlag = true;
    Map<String, String> tailToFleetType;

    public NetworkForDisruptionForAllScenarios(Map<String, String> config, int maxHolding, int intervalHolding) {
        mapOfListOfCopiesWithSameDelayAcrossNWAs = new HashMap<>();
        mapOfSetofCopiesWithSameDelay = new HashMap<>();
        allArcs = new HashMap<>();
        allArcCopyDelays = new HashMap<>();
        tailToFleetType = new HashMap<>();
        mapOfAllDelayCopies = new HashMap<>();
        itineraryNumberMapping = new HashMap<>();
        itineraryToBeSolvedCount = new HashMap<>();
        itineraryToBeRealizedCount = new HashMap<>();
        itineraryToBeSolved = new HashMap<>();
        itineraryToBeSkipped = new HashMap<>();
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
        fleetNonAvailabilityMap = readAirportNonAvailability(configMap);
        fleetCapacityMap = readFleetCapacity(configMap);
        fleetReducedCapacity = readReducedFleetCapacity(configMap);
        distanceMap = getDistanceFleetMap(configMap);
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
        turnTimeMap.put("B712", 35);
        turnTimeMap.put("B111", 35); //just for testing

    }

    public int getTotalNumConnArcs() {
        return totalNumConnArcs;
    }

    public void setTotalNumConnArcs(int totalNumConnArcs) {
        this.totalNumConnArcs = totalNumConnArcs;
    }



    /**
     * Run the FindPaths and get all the alternate paths for all itinerary
     */

    public void loadItinerary(int start_time, int inter_time) {
        //We read in the itinerary here
        //for each line we create the source and demand nodes
        //we generate the itineary by following command
        //        List<List<String>> paths = FindPaths.runDFS(orgNetwork.tailNWaMap, source, demand);
        //pass this list to allscenarios

        //to check num of connection arcs for each scenario
        try {
            FileReader fp_it = new FileReader(configMap.get("input_dir")
                    + configMap.get("itinerary_file") + "_" + start_time+ ".csv");

            BufferedReader br_it = new BufferedReader(fp_it);
            String line;
            this.passengerHeader = br_it.readLine();// reading first line
            int itineraryNumberUsed = 0;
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
                String intermediateLoc = null;
                if (splitValues.length > 8) {
                    intermediateLoc = splitValues[8];
                    //System.out.println("Intermediate used " + intermediateLoc);
                }
                int arc1 = Integer.parseInt(arc1Str)-1;
                int arc2 = -1; //arc2 is -1 if there is no arc2
                Integer itiNumReal = Integer.parseInt(pID);
                if (!arc2Str.equals("na")) {
                    arc2 = Integer.parseInt(arc2Str)-1;
                }
                boolean arc1Found = false;
                boolean itiRealized = false;
                boolean arc2Found = false;
                TopNetworkArc firstArc = null;
                TopNetworkArc secondArc = null;
                for (TopNetworkArc arc : this.arcs) {
                    if (arc1 == arc.originalArcNumber) {
                        firstArc = arc;
                        arc1 = arc.index;
                        arc1Found = true;
                        if (start_time < arc.origTimeOfOriginalArc && arc.origTimeOfOriginalArc <= inter_time) {
                            itineraryToBeRealizedCount.put(itiNumReal, 2); // 2 means complete .. we assume that it is complete
                            itiRealized = true;
                        }
                        itineraryToBeSolvedCount.put(itiNumReal, 2);
                    }
                    if (arc2 == arc.originalArcNumber) {
                        arc2 = arc.index;
                        secondArc = arc;
                        arc2Found = true;
                    }
                }

                if (!arc2Found) {
                    arc2 = -1;
                }

                boolean firstArcEarlierThanStart = false;

                if (!arc1Found && Integer.parseInt(srcT) < Integer.parseInt(configMap.get("start_time"))) {
                    // if the itinerary arc is in the past then we consider it again
                    arc1Found = true; //make it found
                    arc1 = -1;
                    firstArcEarlierThanStart = true;
                    itineraryToBeSolvedCount.put(itiNumReal, 2);
                    itineraryToBeRealizedCount.put(itiNumReal, 2); // 2 means complete .. we assume that it is complete
                    itiRealized = true;
                }

                if (!itiRealized) {
                    itineraryToBeRealizedCount.put(itiNumReal, 0);
                    itineraryToBeSkipped.put(itiNumReal,line);
                    itineraryToBeSolvedCount.put(itiNumReal, 0);
                    continue;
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

                if (itineraryToBeRealizedCount.get(itiNumReal) != null
                        && secondArc != null && inter_time < secondArc.orig_time) {
                    itineraryToBeRealizedCount.put(itiNumReal, 1); // here we see that it is not complete so we set it to
                }

                if (arc1Found && !arc2Found && !arc2Str.equals("na")) { //there is arc1 and arc2 is outside the window
                    itineraryToBeSolvedCount.put(itiNumReal, 1);
                    if (firstArcEarlierThanStart) {
                        if (intermediateLoc == null) {
                            intermediateLoc = allArcs.get(Integer.parseInt(arc2Str)).orig_ASQP;
                        }
                        destination.loc = intermediateLoc;
                        destination.time = Integer.parseInt(destT);
                    } else {
                        destination.loc = firstArc.dest_ASQP;
                        destination.time = firstArc.dest_time + DELAY_ALLOWED;
                    }
                    destination.arcNumber = random.nextInt();
                    destination.copyNumber = random.nextInt();
                }
                source.isOnlyForFindingPathStart = true;
                destination.isOnlyForFindingPathEnd = true;


                int pathSizeLimit=Integer.parseInt(configMap.get("pathSizeLimit"));
                List<List<int[]>> paths = FindPaths.findPaths(tailNWaMap,  tailUsedForFindingPaths, source, destination, pathSizeLimit);
                //printPaths(paths);
                logger.info("This is the size of paths for " + src + " dest " + dest + " "+ paths.size());
                logger.info("OTHER FLAGS " + arc1Found + " second " + arc1Found + " "+ paths.size());

                if (paths.size() == 0) {
                    logger.info("There is no original feasible itinerary.. need atleast one " + src + " " + dest);
                    continue;
                }
                itineraryNumberMapping.put(itineraryNumberUsed, itiNumReal);
                System.out.println("This is the real it number " + itiNumReal);
                itineraryDetailsMap.put(itineraryNumberUsed,
                        new ItineraryDetails(itiNumReal, arc1, arc2,
                                Integer.parseInt(numPassgr), paths, this, Integer.parseInt(destT)));
                itineraryToBeSolved.put(itiNumReal, line);

                for (int i = 0; i < paths.size(); i++) {
                    List<int[]> path = paths.get(i);
                    for (int j = 0; j < path.size(); j++) {
                        int[] arcnumber_copynumber = path.get(j);
                        Map<Integer, List<Integer>> hashMapForItinerary
                                = thetaDetailsMap.get(arcnumber_copynumber[0]+"-"+arcnumber_copynumber[1]);
                        if( hashMapForItinerary == null) {
                            logger.info("Adding map for " + arcnumber_copynumber[0]+"-"+arcnumber_copynumber[1]);
                            hashMapForItinerary = new HashMap();
                            thetaDetailsMap.put(arcnumber_copynumber[0]+"-"+arcnumber_copynumber[1], hashMapForItinerary);
                        }
                        List<Integer> itiNumIndexList = hashMapForItinerary.get(itineraryNumberUsed);
                        if (itiNumIndexList == null) {
                            itiNumIndexList = new ArrayList<>();
                            hashMapForItinerary.put(itineraryNumberUsed, itiNumIndexList);
                        }
                        itiNumIndexList.add(i);

                        // Adding for only arcs

                        Map<Integer, List<Integer>> hashMapForItineraryOnlyArc
                                = thetaDetailsMapOnlyArc.get(arcnumber_copynumber[0]);
                        if( hashMapForItineraryOnlyArc == null) {
                            hashMapForItineraryOnlyArc = new HashMap();
                            thetaDetailsMapOnlyArc.put(String.valueOf(arcnumber_copynumber[0]), hashMapForItineraryOnlyArc);
                        }
                        List<Integer> itiNumIndexListOnlyArc = hashMapForItinerary.get(itineraryNumberUsed);
                        if (itiNumIndexListOnlyArc == null) {
                            itiNumIndexListOnlyArc = new ArrayList<>();
                            hashMapForItineraryOnlyArc.put(itineraryNumberUsed, itiNumIndexListOnlyArc);
                        }
                        itiNumIndexListOnlyArc.add(i);
                    }
                }


                itineraryNumberUsed++; //increment the itineraryNumberUsed by one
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

        File fdirC = new File("allFleet"+ File.separator + configMap.get("output_dir_name")+
                File.separator + "connectionArcs");
        if (!fdirC.exists()) {
            Path pathC = Paths.get("allFleet"+ File.separator + configMap.get("output_dir_name")+
                    File.separator + "connectionArcs");
            Files.createDirectories(pathC);
        }

        System.out.println("Creating connection arc file " + "allFleet"+ File.separator + configMap.get("output_dir_name") +
                File.separator + "connectionArcs" +File.separator+"connection_arcs.txt");
        fileWriterForConnectionArcs = new FileWriter( "allFleet"+ File.separator + configMap.get("output_dir_name") +
                File.separator + "connectionArcs" +File.separator+"connection_arcs.txt");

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

            //We read in the special file for A320 and add it to the existing ciMap and fpMap
            Map<String, SortedSet<Integer>> ciMapA320 = NetworkUtils.getCiMap(configMap);
            Map<String, List<Integer>> fpMapA320 = NetworkUtils.getFPMap(configMap);
            ciMap.putAll(ciMapA320);
            fpMap.putAll(fpMapA320);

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

                if(Integer.parseInt((configMap.get("start_time"))) < f_leg.dept_t &&
                        f_leg.dept_t <= Integer.parseInt((configMap.get("inter_time"))) ) {
                    f_leg.delay1 = Double.parseDouble(splitValues[15+Integer.parseInt(configMap.get("current_scenario"))]);
                }


                logger.debug("delay:" +f_leg.delay1);

                // add to tail fleet map

                tailToFleetType.put(f_leg.tail_num, f_leg.aircraft);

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
                TopNetworkArc tempArcE = new TopNetworkArc();

                if (f_leg.dept_t <= Integer.parseInt(configMap.get("end_time"))) {
                    boolean created = NetworkUtils.copyFlightLeg(f_leg, tempArcE, fpMap, 0);
                    allArcs.put(Integer.parseInt(splitValues[0]), tempArcE);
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

        List<TopNetworkArc> orginalArcsAllFleetTypes = new ArrayList<>();
        orginalArcsAllFleetTypes.addAll(arcs);
        NetworkUtils.createNewArcs(orginalArcsAllFleetTypes, max_window, interv, ciMap, fpMap);
        for (int i = 0; i < orginalArcsAllFleetTypes.size(); i++) {
            orginalArcsAllFleetTypes.get(i).arcnumber = i; //assign unique arc numbers
        }

        for(String type:typeTailMap.keySet()) { //for each aircraft type
            Set<String> tailSet = typeTailMap.get(type); //get the set of tailnumbers for this aircraft type
            //create new arcs of copies
            for(String tail:tailSet) {
                NWa newNWa = new NWa(tail, orginalArcsAllFleetTypes , flightLegOriginsMap, ciMap, fpMap,
                        counterMap,fileWriterForConnectionArcs, new ArrayList<TopNetworkArc>(dnInputMap.values()),
                        snFileLines, configMap, fleetNonAvailabilityMap, type,
                        distanceMap, fleetCapacityMap, fleetReducedCapacity,
                        mapOfListOfCopiesWithSameDelayAcrossNWAs,
                        mapOfSetofCopiesWithSameDelay,
                        mapOfAllDelayCopies,tailUsedForFindingPaths, allArcCopyDelays);
                tailNWaMap.put(tail, newNWa);
                if (tailUsedForFindingPaths == null) {
                    tailUsedForFindingPaths = tail;
                }
            }
        }


        /*for(String type:typeTailMap.keySet()) { //for each aircraft type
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
        }*/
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


    public Map<String, Map<String,NavigableMap<Integer,Integer>>> readAirportNonAvailability(Map<String,String> configMap){

        Map<String, Map<String,NavigableMap<Integer,Integer>>> fleetAvailableMap = new HashMap<>();

        FileReader fp = null;
        try {

            fp = new FileReader(configMap.get("input_dir")+"fleetNonAvailability.csv"); //local
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }
        BufferedReader br = new BufferedReader(fp);

        try
        {
            //aircraft_type    airport    start_time     end_time
            String line1 = br.readLine();
            while ((line1  = br.readLine() )   != null) {
                String[] temp = line1.trim().split("\\s*,\\s*");
                String fleetType = temp[0].trim();
                checkFleetType(fleetType);
                String airport = temp[1].trim();
                checkAirport(airport);
                String startTime = temp[2].trim();
                String endTime = temp[3].trim();
                Map<String, NavigableMap<Integer, Integer>> insideAirportAvailableMap = fleetAvailableMap.get(fleetType);
                if (insideAirportAvailableMap == null) {
                    insideAirportAvailableMap = new HashMap<>();
                    fleetAvailableMap.put(fleetType, insideAirportAvailableMap);
                }
                NavigableMap<Integer,Integer> notAvailableRangeMap = insideAirportAvailableMap.get(airport);
                if (notAvailableRangeMap == null) {
                    notAvailableRangeMap = new TreeMap<>();
                    insideAirportAvailableMap.put(airport, notAvailableRangeMap);
                    notAvailableRangeMap.put(Integer.parseInt(startTime), Integer.parseInt(endTime));
                } else {
                    notAvailableRangeMap.put(Integer.parseInt(startTime), Integer.parseInt(endTime));
                }

            }

        } catch (IOException e) {
            System.out.println("File opening error " + e);
        }

        return fleetAvailableMap;
    }

    public Map<String, NavigableMap<Integer,Double>> readReducedFleetCapacity(Map<String,String> configMap){
        Map<String, NavigableMap<Integer,Double>> readFleetCapacityMap = new HashMap<>();
        FileReader fp = null;
        try {

            fp = new FileReader(configMap.get("input_dir")+"fleetNonAvailability.csv"); //local
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }
        BufferedReader br = new BufferedReader(fp);
        try
        {
            String line1 = br.readLine();
            while ((line1  = br.readLine() )   != null) {
                String[] temp = line1.trim().split("\\s*,\\s*");
                String fleetType = temp[0].trim();
                checkFleetType(fleetType);
                String airport = temp[1].trim();
                checkAirport(airport);
                String startTime = temp[2].trim();
                String distanceOne = temp[4].trim();
                String capacityRate = temp[5].trim();
                String key = fleetType+"-"+airport+"-"+startTime;
                logger.info("putting in reduced cap map " + key);
                NavigableMap<Integer, Double> capacityMap = readFleetCapacityMap.get(key);
                if (capacityMap == null) {
                    capacityMap = new TreeMap<>();
                    readFleetCapacityMap.put(key,capacityMap);
                }
                capacityMap.put(Integer.parseInt(distanceOne), Double.parseDouble(capacityRate));
            }

        } catch (IOException e) {
            System.out.println("File opening error " + e);
        }
        return readFleetCapacityMap;
    }


    public Map<String, NavigableMap<Integer,String>> readFleetCapacity(Map<String,String> configMap){
        Map<String, NavigableMap<Integer,String>> readFleetCapacityMap = new HashMap<>();
        FileReader fp = null;
        try {

            fp = new FileReader(configMap.get("input_dir")+"fleetCapacity_newFormat.csv"); //local
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }
        BufferedReader br = new BufferedReader(fp);
        try
        {
            String line1 = br.readLine();
            while ((line1  = br.readLine() )   != null) {
                String[] temp = line1.trim().split("\\s*,\\s*");
                String fleetType = temp[0].trim();
                checkFleetType(fleetType);
                String distanceOne = temp[1].trim();
                String slope = temp[2].trim();
                String intercept = temp[3].trim();
                String value = slope+";"+intercept;
                logger.info("putting in capacity map " + fleetType + " " + Integer.parseInt(distanceOne) + " " + value);
                NavigableMap<Integer, String> capacityMap = readFleetCapacityMap.get(fleetType);
                if (capacityMap == null) {
                    capacityMap = new TreeMap<>();
                    readFleetCapacityMap.put(fleetType,capacityMap);
                }
                capacityMap.put(Integer.parseInt(distanceOne), value);
            }

        } catch (IOException e) {
            System.out.println("File opening error " + e);
        }
        return readFleetCapacityMap;
    }
    public static void printPaths(List<List<int[]> > paths) {
        for (List<int[]> strings : paths) {
            for (int[] s : strings) {
                //String[] parts = s.split("-");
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

            fp = new FileReader(configMap.get("input_dir")+ configMap.get("input_file_sch"));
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
                String originDestinKey = temp[3].trim() +"_" + temp[5].trim(); //origin_destination
                String distance = temp[15].trim();
                Integer a = distanceFleetMap.get(originDestinKey);
                if (a == null) {
                    if (distance.equals("") || distance.equals("-1")) {
                        distanceFleetMap.put(originDestinKey, 100); // jane hypothetical 100
                    } else {
                        distanceFleetMap.put(originDestinKey, Integer.parseInt(distance));
                    }
                }
            }
        } catch (Exception e ) {
            e.printStackTrace();
        }
        return distanceFleetMap;
    }

    public void checkFleetType(String fleetType) {
        if (fleetType.length() !=4) {
            throw new RuntimeException("Error in parsing fleet type.. contains weird characters \"" + fleetType+"\"");
        }
    }

    public void checkAirport(String airport) {
        if (airport.length() != 3) {
            throw new RuntimeException("Error in parsing airport .. contains weird characters");
        }
    }




}
