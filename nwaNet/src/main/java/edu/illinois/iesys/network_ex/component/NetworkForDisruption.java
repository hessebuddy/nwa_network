package edu.illinois.iesys.network_ex.component;

import org.apache.log4j.Logger;

import java.io.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NetworkForDisruption {
    private static Logger logger = Logger.getLogger(NetworkForDisruption.class);
    private int totalNumConnArcs;
    int number_of_flightlegs;
    int leg_count;
    int maxCopyNum;
    boolean doTwisting = true;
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
    public NetworkForDisruption(Map<String, String> config, int scenarioPassed) {
        configMap = config;
        dnInputMap = new HashMap<>();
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
        scenario = scenarioPassed;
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
    public int readTopSortedNetwork() {

        FileReader fp = null;
        FileReader fp1 = null;
        FileReader fp2 = null;
        FileWriter fileWriterForConnectionArcs = null;
        try {
            doTwisting = true;
            //fp = new FileReader("inputs"+ File.separator + "SimpleTwoFlightLegs.txt");// 207002.0
            //fp = new FileReader("inputs"+ File.separator +"2days"+File.separator+"FP_Simple_7FlightLegs.csv"); //to check if turn time addition is working
            //fp = new FileReader("inputs"+ File.separator +"2days"+File.separator+ file_shedule); //local
            fp = new FileReader(configMap.get("input_dir")+ configMap.get("input_file_sch"));
            //fp = new FileReader("inputs"+ File.separator +"2days"+File.separator +"TypeMD88_dis.csv");
           //fp = new FileReader("TypeMD88_dis.csv"); //server
            //fp = new FileReader("inputs"+ File.separator +"2days"+File.separator+"TypeB752_dis.csv");//local
            //fp = new FileReader("TypeB763_292.csv");//obj= 1.4400596E7
            //fp = new FileReader("inputs"+ File.separator +"TypeB764_day17.csv");
            //fp = new FileReader("inputs"+ File.separator +"2days"+File.separator + file_shedule);
           //fp = new FileReader(file_shedule); //server
            //fp = new FileReader("TypeB763_dis1.csv");
            //fp = new FileReader("TypeMD88_dis.csv");
            //fp = new FileReader("TypeB739_188.csv");
            //fp = new FileReader("NewInputs_4.txt"); //obj= 152609.0
            //fp = new FileReader("NewInputs_1007.txt");
            //fp1 = new FileReader("sample_flight_plan.txt");
            //fp1 = new FileReader("inputs"+ File.separator  + "2days" + File.separator+"fp_MD88.csv"); //local
           //fp1 = new FileReader("inputs"+ File.separator +"2days"+File.separator+ file_flightPlan); //local
            fp1 = new FileReader(configMap.get("input_dir")+configMap.get("input_file_fp"));

            //fp1 = new FileReader("inputs"+ File.separator  + "2days" + File.separator+"BothMedLongNewMD90.txt");
            //fp1 = new FileReader("fp_MD88.csv"); //server
            //fp1 = new FileReader("BothMedLongNewMD88.txt"); //server
            //fp1 = new FileReader("BothMedLongNewTime.txt");
            //fp1 = new FileReader("inputs"+ File.separator + "LongHaul.txt");
            //fp1 = new FileReader("inputs"+ File.separator +"FP_Simple_TwoFlightLegs.txt");
            //fp1 = new FileReader("FP_4FlightLegs.txt");
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }

        try {
            fileWriterForConnectionArcs = new FileWriter( "connection_arcs.txt");
        } catch (IOException e) {
            e.printStackTrace();
        }

        //BufferedReader br0 = new BufferedReader(fp0);
        BufferedReader br = new BufferedReader(fp);
        BufferedReader br1 = new BufferedReader(fp1);

        Pattern p = Pattern.compile("(number_of_flightlegs = )(\\d+)");

        try {
            String line = br.readLine();
            Matcher m = p.matcher(line);
            m.find();
            //number_of_flightlegs = Integer.parseInt(m.group(2));

            String line1;// = br1.readLine();
            while ((line1  = br1.readLine() )   != null) {
                //LegId,CI,type,custAircraft,subType,arrivalFuel,payLoad,maxPayLoad,cruiseMode,planNumber,depWeight,arrWeight,depFuel,fuelBurn,flightTime,costInUSD
                String[] temp = line1.trim().split("\\s*,\\s*");
                String[] parts = temp[0].split("_"); //the first column contains string split by '_'
                //String airline = parts[0]; // airline
                String orgAirpt = parts[0]; //origin airport
                String destAirpt = parts[1]; //destination airport
                String atype = parts[2]; // aircraft type
                String costInx = parts[3]; //cost index
                String ciKey = parts[0] + parts[1] + parts[2]; //origin + destination + fleet type
                String fpKey = parts[0] + parts[1] + parts[2] + "CI"+parts[3]; //origin + destination + fleet type + cost index
                Integer ciVal = Integer.parseInt(temp[1]);

                Integer fuelBurn = Integer.parseInt(temp[13]); //fuel burn
                Integer flightTime = Integer.parseInt(temp[14]); // flight time
                //We can add more column info if needed....

                interv = 10;//Integer.parseInt(splitV[0]);
                max_window = 90; //Integer.parseInt(splitV[1]);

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
                    //System.out.println(fpKey);
                    //System.out.println("fpKey:"+fpKey +" "+"fpValue"+fpMap.get(fpKey));
                }
            }

            readNewCiFile = false;
            if (readNewCiFile == true ) {
                ciMap = NetworkUtils.getCiMap();
                fpMap = NetworkUtils.getFPMap();
            }

            /**
             * if we do not want to do twisting
             * turn the flag to false it will clear the hashmap and therefore no twisting
             * will happen
             */
            if (doTwisting == false ) {
                ciMap.clear();
            }

            // default CI value is set to 30 and we remove 30 in the list of CI
            for(Map.Entry <String, SortedSet<Integer>> entry:ciMap.entrySet()) {
                boolean jane = entry.getValue().remove(30);
                if(jane==false){
                    throw new RuntimeException("ciKey 30 is missing:" + entry.getKey());
                    //System.out.println(("ciKey 100 is missing:" + entry.getKey()));
                }
            }
        } catch (IOException e) {
            System.out.println("File opening error " + e);
        }
    /*   for(HashMap.Entry entry:fpMap.entrySet()) {
            System.out.println(" fpKey: " + entry.getKey() + " fpValue: " + ((List<Integer>)entry.getValue()).get(0) +" " +((List<Integer>)entry.getValue()).get(1) );
        }*/

/*       for(HashMap.Entry entry:ciMap.entrySet()) {
            System.out.println(" ciKey: " + entry.getKey() + " ciValue: " + entry.getValue() );
        }*/
        arcs = new ArrayList<TopNetworkArc>();
        reverseLookupForConnectionArc = new HashMap<Integer, TopConnectionArc>();
        //nodes = new edu.illinois.iesys.network_ex.component.Node[2 * number_of_flightlegs];

		/*
		 * This loop is used to populate the variables of the arcs nodes and
		 * flight legs 1 4 203 MSY 253 IAH 985 1095 1
		 */
        try {
            String line;
            while ((line = br.readLine()) != null){
                String splitValues[] = line.trim().split("\\s*,\\s*");
                TopNetworkFlightLeg f_leg = new TopNetworkFlightLeg();
                //System.out.println(splitValues[6] + " " + splitValues[7]);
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
                f_leg.delay1 = Integer.parseInt(splitValues[13 + scenario]); // delay from scenario 1 -14

                if (tailNumberCiMap.get(tailNum) == null) {
                    Set<String> setOfCIOrgDest = new HashSet<String>();
                    setOfCIOrgDest.add(f_leg.org + f_leg.des + f_leg.aircraft);
                    tailNumberCiMap.put(tailNum, setOfCIOrgDest);
                } else {
                    tailNumberCiMap.get(tailNum).add(f_leg.org + f_leg.des + f_leg.aircraft);
                }

                //turn time calculation
                Integer turnTime = turnTimeMap.get(splitValues[9]); //in minutes
                Integer turnTimeFromInput = Integer.parseInt(splitValues[28]);//reading extra col; the time is in seconds
                if (turnTimeFromInput < turnTime * 60) {
                    f_leg.arrv_t = f_leg.arrv_t + turnTimeFromInput; //in seconds
                } else {
                    f_leg.arrv_t = f_leg.arrv_t + turnTime * 60; //in seconds
                }

                //System.out.println(turnTimeFromInput/ 60);
                // System.out.println(f_leg[i1].arrv_t);
            /*if (ciMap.keySet().contains(f_leg[i1].org + f_leg[i1].des + f_leg[i1].aircraft) == false) {
                //System.out.println(f_leg[i1].org+f_leg[i1].des+f_leg[i1].aircraft);
                leg_not_count = leg_not_count + 1;
            }
            leg_count = leg_count + 1;*/
                // Do for all
                //NEW CHANGE: March/26/2015

                TopNetworkArc tempArc = new TopNetworkArc();

                if ((Integer.parseInt(configMap.get("start_time"))< f_leg.dept_t) && (f_leg.dept_t< Integer.parseInt(configMap.get("end_time"))) ) {
                    boolean created = NetworkUtils.copyFlightLeg(f_leg, tempArc, fpMap, number_of_flightlegs);
                    indexForArcNumMap.put(tempArc.arcnumber, number_of_flightlegs);
                    number_of_flightlegs++; // increase the flight leg count
                    arcs.add(tempArc); //add to the list
                    // get the dn map
                    NetworkUtils.populateMapForDnInput(dnInputMap, tempArc);
                    logger.debug(tempArc.tailNum + " " + tempArc.orig_ASQP);
                    logger.info(dnInputMap.get(tempArc.tailNum).orig_time+" "+dnInputMap.get(tempArc.tailNum).orig_ASQP);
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
                NWa newNWa = new NWa(tail, topNetworkArcList , max_window, interv, ciMap, fpMap,
                        counterMap,fileWriterForConnectionArcs, configMap.get("input_dir"),
                        configMap, new ArrayList<TopNetworkArc>(dnInputMap.values()));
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
                reverseLookUpForTailNumber.put(keyForReverseLookUp,valueForReverseLookUp); //this is storing the arc's copy belongs to which tail number's nwa
            }

        }


        for(Map.Entry<Integer, Integer>entry0:counterMap.entrySet()){
            Integer numOfCopy=entry0.getValue();
            if(maxCopyNum<=numOfCopy)
            {
                maxCopyNum = numOfCopy;
            }
        }
        System.out.println("max_copy_number="+maxCopyNum);

        File fout3 = new File("tail.txt");
        FileOutputStream fos3 = null;
        try {
            fos3 = new FileOutputStream(fout3);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        BufferedWriter bw3 = new BufferedWriter(new OutputStreamWriter(fos3));


        for(Map.Entry<String,NWa>entry1:tailNWaMap.entrySet()){
            List<TopNetworkArcContainer> arcContainers=entry1.getValue().getTopNetworkArcContainerList();
            String tailNum1 = entry1.getKey();
            for (int i = 0; i < arcContainers.size(); i++) {
                logger.debug("tail num: " + entry1.getKey() + " " + arcContainers.get(i).copyNum + " " +  arcContainers.get(i).arc1.flight_num + " " + arcContainers.get(i).arc1.tailNum);
                try {
                    bw3.write("tail num: " + entry1.getKey() + " " + "flight number: " + arcContainers.get(i).arc1.flight_num + " " + "flight-tail number: " + arcContainers.get(i).arc1.tailNum);
                    bw3.write("\n");
                } catch (IOException e) {
                    e.printStackTrace();
                }

            }
        }

        try {
            bw3.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

        for(String type:typeTailMap.keySet()) { //for each aircraft type
            String airType = type;
            Set<String> tailSet = typeTailMap.get(type); //get the set of tailnumbers for this aircraft type
            //List<TopNetworkArc> topNetworkArcList = typeFlightMap.get(type); //get the list of arcs for this aircraft type
            if(airType.contains("B764"))
                for(String tail:tailSet) {
                    logger.debug("type: " + airType + " " + tailSet);
                }
        }
     return 1;
    }


}
