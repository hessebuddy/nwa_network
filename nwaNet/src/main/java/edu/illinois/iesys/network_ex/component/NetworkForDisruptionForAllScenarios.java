package edu.illinois.iesys.network_ex.component;

import org.apache.log4j.Logger;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NetworkForDisruptionForAllScenarios {
    private static Logger logger = Logger.getLogger(NetworkForDisruptionForAllScenarios.class);
    private int totalNumConnArcs;
    int number_of_flightlegs;
    int leg_count;
    int maxCopyNum;
    int maxOriginalArcNumber = 0; //Get the maximum flight link id
    int totalNumberOfArcsIncludingCopies=0;
    boolean readNewCiFile = false;
    Map<Integer,TopNetworkArc> arcs;
    int max_window;
    int interv;
    int averagingScenario = 0; // which scenario to run
    int currentScenario = 0;
    Map<String, SortedSet<Integer>> ciMap; //map for Cost Index with different origin + destination + aircraft type
    Map<String, List<Integer>> fpMap; // map for flight plan including fuel burn and flight time
    Map<String,List<TopNetworkArc>> typeFlightMap; //map for flight legs : key is aircraft type and value is list of original arcs(flight legs)
    Map<String, SortedSet<String>> typeTailMap; // map for tail number: key is aircraft type and value is set of tail number
    Map<String, NWa> tailNWaMap; // key is tail number and values is NWa
    Map<Integer, Integer> counterMap; //store counter for each flight leg
    Map<Integer, List<TopNetworkArcContainer>> topNetworkArcContainerMap;
    Map<Integer, TopConnectionArc> reverseLookupForConnectionArc; //store connection arc reverse lookup
    Map<String, Set<String>> tailNumberCiMap; //map for tail Number and set of  different origin + destination + aircraft type
    Map<String, String> reverseLookUpForTailNumber; //map to get tail number from arc number and copy number
    Map<String, Integer> turnTimeMap; //map to get turn time for each fleet type
    Map<Integer, Integer> indexForArcNumMap; //map between index and original arc number
    Map<String, String> configMap;
    Map<String, TopNetworkArc> dnInputMap;
    Map<String, TopNetworkArc> dnInputMapTest;
    Map<Integer, Map<Integer, Double>> scenrioDeptTimeDelayMapLGA; // map for scenario number as key and DeptTimeDelayMap as value
    Map<Integer, Map<Integer, Double>> scenrioDeptTimeDelayMapATL; // map for scenario number as key and DeptTimeDelayMap as value
    Map<Integer, Map<Integer, Double>> scenrioDeptTimeDelayMapDTW; // map for scenario number as key and DeptTimeDelayMap as value
    Map<Integer, Map<Integer, Double>> scenrioDeptTimeDelayMapJFK; // map for scenario number as key and DeptTimeDelayMap as value
    Map<Integer, Map<Integer, Double>> scenrioDeptTimeDelayMapMSP; // map for scenario number as key and DeptTimeDelayMap as value
    Map<Integer, Map<Integer, Double>> scenrioDeptTimeDelayMapSLC; // map for scenario number as key and DeptTimeDelayMap as value
    List<String> snFileLines;
    Map<String, Integer> flightLegOriginsMap;
    public NetworkForDisruptionForAllScenarios(Map<String, String> config, int delayScenario, int currentSc,
                                               int maxHolding, int intervalHolding) {
        configMap = config;
        dnInputMap = new HashMap<>();
        dnInputMapTest = new HashMap<>();
        flightLegOriginsMap = new HashMap<>();
        indexForArcNumMap = new HashMap<Integer, Integer>();
        counterMap = new HashMap<Integer, Integer>();
        topNetworkArcContainerMap = new HashMap<>();
        tailNWaMap = new HashMap<String, NWa>();
        ciMap = new HashMap<String, SortedSet<Integer>>();
        tailNumberCiMap = new HashMap<String, Set<String>>();
        fpMap = new HashMap<String, List<Integer>>();
        typeFlightMap = new HashMap<String, List<TopNetworkArc>>();
        typeTailMap = new HashMap<String, SortedSet<String>>();
        reverseLookUpForTailNumber = new HashMap<String, String>();
        turnTimeMap = new HashMap<String, Integer>();
        scenrioDeptTimeDelayMapLGA = new HashMap<Integer, Map<Integer, Double>> ();
        snFileLines = new ArrayList<>();
        currentScenario = currentSc;
        averagingScenario = delayScenario;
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

    public int readTopSortedNetwork(int equationNumber,
                                    Integer scenarioIndex,
                                    Integer interTime1,
                                    Integer interTime2, Integer interMaxwin) throws IOException {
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
        FileReader fpScenario = null;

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
                    File.separator + "connectionArcs" +File.separator+"connection_arcs_"+scenarioIndex+".txt");
        } catch (IOException e) {
            e.printStackTrace();
        }

        BufferedReader br = new BufferedReader(fp);
        BufferedReader br1 = new BufferedReader(fp1);

        String fileNameStocasticLGA = configMap.get("input_dir")+configMap.get("input_file_scheduleDepLGA");
        scenrioDeptTimeDelayMapLGA = NetworkUtils.getStocasticDelay(fileNameStocasticLGA);

        String fileNameStocasticATL = configMap.get("input_dir")+configMap.get("input_file_scheduleDepATL");
        scenrioDeptTimeDelayMapATL = NetworkUtils.getStocasticDelay(fileNameStocasticATL);

        String fileNameStocasticDTW = configMap.get("input_dir")+configMap.get("input_file_scheduleDepDTW");
        scenrioDeptTimeDelayMapDTW = NetworkUtils.getStocasticDelay(fileNameStocasticDTW);

        String fileNameStocasticJFK = configMap.get("input_dir")+configMap.get("input_file_scheduleDepJFK");
        scenrioDeptTimeDelayMapJFK = NetworkUtils.getStocasticDelay(fileNameStocasticJFK);

        String fileNameStocasticMSP = configMap.get("input_dir")+configMap.get("input_file_scheduleDepMSP");
        scenrioDeptTimeDelayMapMSP = NetworkUtils.getStocasticDelay(fileNameStocasticMSP);

        String fileNameStocasticSLC = configMap.get("input_dir")+configMap.get("input_file_scheduleDepSLC");
        scenrioDeptTimeDelayMapSLC = NetworkUtils.getStocasticDelay(fileNameStocasticSLC);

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

        arcs = new HashMap<>();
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

                logger.debug(" line:"+line);
                int delay_idx = timeList.get(0);
                //up to t1, we have all the same disruptions. but from t1, (7) and (8) has different disruptions
                if(equationNumber == 6) {
                    f_leg.delay1 = Double.parseDouble(splitValues[14 + currentScenario]);
                    logger.info(f_leg.tail_num +" f_leg's delay:" + f_leg.delay1 + " " + equationNumber);
                } else if(equationNumber > 6 && (Integer.parseInt(configMap.get("start_time")) < f_leg.dept_t) &&
                        (f_leg.dept_t <= interTime1)) {
                    f_leg.delay1 = Double.parseDouble(splitValues[14 + currentScenario]);
                    logger.info(f_leg.tail_num +" f_leg's delay:" + f_leg.delay1 + " " + equationNumber);
                } else if ( equationNumber > 6 && (interTime1 < f_leg.dept_t)) {
                    f_leg.delay1 = Double.parseDouble(splitValues[14 + averagingScenario]);
                    logger.info(f_leg.tail_num +" f_leg's delay:" + f_leg.delay1 + " " + equationNumber);
                    /*if (f_leg.dept_t <= interList.get(scenario)+3600) {
                        f_leg.delay1 = Double.parseDouble(splitValues[14 + Integer.parseInt(configMap.get("current_scenario"))]);
                    }
                    if(f_leg.org.equals("LGA") ) {
                        for(int i=0; i<timeList.size()-1; i++) {
                            if((timeList.get(i)< f_leg.dept_t) && (f_leg.dept_t <= timeList.get(i+1))) {
                                delay_idx = timeList.get(i+1);
                            }
                        }
                        f_leg.delay1 = scenrioDeptTimeDelayMapLGA.get(scenarioRead).get(delay_idx);
                        //System.out.println("stochastic delay at LGA:" + f_leg.delay1);

                    }

                    if(f_leg.org.equals("ATL") ) {
                        for(int i=0; i<timeList.size()-1; i++) {
                            if((timeList.get(i)< f_leg.dept_t) && (f_leg.dept_t <= timeList.get(i+1))) {
                                delay_idx = timeList.get(i+1);
                            }
                        }
                        f_leg.delay1 = scenrioDeptTimeDelayMapATL.get(scenarioRead).get(delay_idx);
                        //System.out.println("stochastic delay at ATL:" + f_leg.delay1);

                    }

                    if(f_leg.org.equals("DTW") ) {
                        for(int i=0; i<timeList.size()-1; i++) {
                            if((timeList.get(i)< f_leg.dept_t) && (f_leg.dept_t <= timeList.get(i+1))) {
                                delay_idx = timeList.get(i+1);
                            }
                        }
                        f_leg.delay1 = scenrioDeptTimeDelayMapDTW.get(scenarioRead).get(delay_idx);
                        //System.out.println("stochastic delay at DTW:" + f_leg.delay1);

                    }

                    if(f_leg.org.equals("JFK") ) {
                        for(int i=0; i<timeList.size()-1; i++) {
                            if((timeList.get(i)< f_leg.dept_t) && (f_leg.dept_t <= timeList.get(i+1))) {
                                delay_idx = timeList.get(i+1);
                            }
                        }
                        f_leg.delay1 = scenrioDeptTimeDelayMapJFK.get(scenarioRead).get(delay_idx);
                        //System.out.println("stochastic delay at JFK:" + f_leg.delay1);

                    }

                    if(f_leg.org.equals("MSP") ) {
                        for(int i=0; i<timeList.size()-1; i++) {
                            if((timeList.get(i)< f_leg.dept_t) && (f_leg.dept_t <= timeList.get(i+1))) {
                                delay_idx = timeList.get(i+1);
                            }
                        }
                        f_leg.delay1 = scenrioDeptTimeDelayMapMSP.get(scenarioRead).get(delay_idx);
                        //System.out.println("stochastic delay at MSP:" + f_leg.delay1);

                    }

                    if(f_leg.org.equals("SLC") ) {
                        for(int i=0; i<timeList.size()-1; i++) {
                            if((timeList.get(i)< f_leg.dept_t) && (f_leg.dept_t <= timeList.get(i+1))) {
                                delay_idx = timeList.get(i+1);
                            }
                        }
                        f_leg.delay1 = scenrioDeptTimeDelayMapSLC.get(scenarioRead).get(delay_idx);
                        //System.out.println("stochastic delay at SLC:" + f_leg.delay1);

                    }
*/

                }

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
                Integer turnTimeFromInput = Integer.parseInt(splitValues[76]);//reading extra col for BTS delay
                if (turnTimeFromInput < turnTime * 60) {
                    f_leg.arrv_t = f_leg.arrv_t + turnTimeFromInput; //in seconds
                } else {
                    f_leg.arrv_t = f_leg.arrv_t + turnTime * 60; //in seconds
                }

                logger.info("turn time:" +turnTime);
                TopNetworkArc tempArc = new TopNetworkArc();

                if (((Integer.parseInt(configMap.get("start_time"))< f_leg.dept_t) && (f_leg.dept_t<= Integer.parseInt(configMap.get("end_time"))) )) {
                    boolean created = NetworkUtils.copyFlightLeg(f_leg, tempArc, fpMap, number_of_flightlegs);
                    indexForArcNumMap.put(tempArc.arcnumber, number_of_flightlegs);
                    number_of_flightlegs++; // increase the flight leg count that will increment the index of the arc
                    arcs.put(f_leg.FlightLinkID, tempArc); //add to the list
                    if ( maxOriginalArcNumber < f_leg.FlightLinkID) {
                        maxOriginalArcNumber = f_leg.FlightLinkID;
                    }
                    // get the dn map
                    NetworkUtils.populateMapForDnInput(dnInputMap, dnInputMapTest, tempArc);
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
        for(TopNetworkArc f:arcs.values()) {
            List<TopNetworkArc> arcs0=typeFlightMap.get(f.airType);
            if(arcs0 == null){
                List<TopNetworkArc> arcs1=new ArrayList<TopNetworkArc>();
                arcs1.add(f);
                typeFlightMap.put(f.airType,arcs1);
            } else {
                arcs0.add(f);
            }
        }

        for(TopNetworkArc f:arcs.values()) {
            logger.debug("arcs Here: " + f.originalArcNumber);
        }

        // typeTailMap get values from list of original arcs
        for(TopNetworkArc f:arcs.values()) {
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
        for(TopNetworkArc f:arcs.values()) {
            counterMap.put(f.originalArcNumber, 0);
        }



            for(String type:typeTailMap.keySet()) { //for each aircraft type
            Set<String> tailSet = typeTailMap.get(type); //get the set of tailnumbers for this aircraft type
            List<TopNetworkArc> topNetworkArcList = typeFlightMap.get(type); //get the list of arcs for this aircraft type

                //create new arcs of copies
            NetworkUtils.createNewArcs(topNetworkArcList, max_window, interv, ciMap, fpMap, interTime1, equationNumber, interMaxwin);
            for (String tail: dnInputMap.keySet()) {
                if (dnInputMap.get(tail).arcnumber != dnInputMapTest.get(tail).arcnumber) {
                    throw new RuntimeException("The Dn node is at different location");
                }
            }
            for(String tail:tailSet) {
                NWa newNWa = new NWa(tail, topNetworkArcList , flightLegOriginsMap, ciMap, fpMap,
                        counterMap,fileWriterForConnectionArcs, new ArrayList<TopNetworkArc>(dnInputMap.values()),
                        snFileLines, configMap, equationNumber, interTime1, topNetworkArcContainerMap); // pass the real scenario (1 for eq8 2 for eq7)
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
        // keep track of tail number for each arc container ( to figure out each i,j is belonging to which tail number)
        for(Map.Entry <String, NWa> entry:tailNWaMap.entrySet()) {
            NWa nwa = entry.getValue();
            List<TopNetworkArcContainer> topNetworkArcContainerList = nwa.getTopNetworkArcContainerList();
            for(TopNetworkArcContainer topNetworkArcContainer:topNetworkArcContainerList){
                Integer arcNumber = topNetworkArcContainer.arc1.originalArcNumber;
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


}
