package edu.illinois.iesys.network_ex.component;

import edu.illinois.iesys.network_ex.component.Node;
import ilog.cplex.IloCplex;
import org.apache.log4j.Logger;

import java.io.*;
import java.util.*;

public class NetworkUtils {
    private static Logger logger = Logger.getLogger(NetworkUtils.class);

	/*
	 * This function takes in source Flight leg as first parameter and arc as
	 * second parameter and creates the arc from the flight leg
	 */

    public static boolean copyFlightLeg(TopNetworkFlightLeg F1, TopNetworkArc arc, Map<String, List<Integer>> fpMap, int index) {
        int l;
        arc.index= index;
        arc.arcnumber = F1.FlightLinkID;
        arc.originalArcNumber = F1.FlightLinkID;
        arc.day = F1.day;
        arc.flight_num = F1.f_num;
        arc.orig_top_number = F1.org_num;
        arc.dest_top_number = F1.des_num;
        arc.orig_ASQP = F1.org;
        arc.dest_ASQP = F1.des;
        arc.orig_time = F1.dept_t + F1.delay1*60;// origin time in seconds
        if (F1.arrv_t < F1.dept_t)
            l = 1;
        else
            l = 0;
        arc.dest_time = arc.orig_time + (F1.arrv_t-F1.dept_t); //origin time + flight time



        //classify which haul the flight leg belong to

        logger.debug("flight_time=" + F1.flightTime);
        if(F1.flightTime < 180.0) {
            arc.haulType = 1 ; //short haul
        }
        else if(F1.flightTime >= 180.0 && F1.flightTime <360.0) {
            arc.haulType = 2; //medium haul
        } else {
            arc.haulType = 3 ; //long haul
        }

        arc.flight_arc = 1;
        arc.count = 0;
        arc.distance = F1.distance;
        arc.airType = F1.aircraft; //added to incorporate aircraft info
        arc.tailNum = F1.tail_num;
        arc.CI = 30; // Cost Index for original flight leg is set to 0
        // added September/17/2016
        arc.isDestinationOfNWA =  F1.isDestinationOfTImeNet;
        arc.isOriginOfNWA = F1.isOriginOfTimeNet;
        String fpKey = arc.orig_ASQP.trim() + arc.dest_ASQP.trim() + arc.airType.trim() + "CI"+arc.CI;
        List<Integer> fpVal = fpMap.get(fpKey);
        arc.delay = F1.delay1;
        if (fpVal == null) {
            //System.out.println("This is missing from the second file " + arc.orig_ASQP + "_" + arc.dest_ASQP + "_" + arc.airType + "_" + arc.CI);
            arc.fuelBurn = 0;
            //arc.delay =0;
            return false;
        } else {
            Integer fuelBurn = fpVal.get(0);
            //System.out.println("The fuel burnt for ciO " + fuelBurn);
            arc.fuelBurn = fuelBurn;
            //arc.delay =0;
        }
        return true;
    }


    /* This part has been modified from last version of code capturing change of block time
     * For each interval within the max window, it will create copy of arc.
     * bInterval is the interval for expanding or shrinking block times
     * positive values means increasing block time
     * negative is reducing
     */
    public static int createNewArcs(List<TopNetworkArc> arcList, int maxWindow, int interval, Map<String, SortedSet<Integer>> ciMap, Map<String, List<Integer>> fpMap) {
        int numberArcs = arcList.size();
        int longHaul = 0;

        for (int i = 0; i < numberArcs; i++) {
            TopNetworkArc topNetworkArc = arcList.get(i);
            String ciKey = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim();
            //System.out.println("new ci " + ciKey);
            Set<Integer> ciSet = ciMap.get(ciKey);

            //This for loop is added to create arc copy for block intervals from the zero shifting of interval
            //twisting the first arc copy (original)

            if(ciSet != null) {
                 for (Integer ci : ciSet) {
                    String fpKey = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + ci.toString();
                    //getting CI 30 value
                    String fpKeyCI30 = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + 30;
                    String fpKeyCI0 = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + 0;
                    String fpKeyCI70 = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + 70;
                     String fpKeyCI100 = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + 100;
                     String fpKeyCI700 = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + 700;
                     List<Integer> fpValCI30 = fpMap.get(fpKeyCI30);
                    List<Integer> fpValCI0 = fpMap.get(fpKeyCI0);
                   List<Integer> fpValCI70 = fpMap.get(fpKeyCI70);
                    List<Integer> fpValCI100 = fpMap.get(fpKeyCI100);
                    List<Integer> fpValCI700 = fpMap.get(fpKeyCI700);

                    Integer flightTimeCI30 = fpValCI30.get(1);
 //                   Integer flightTimeCI70 = fpValCI70.get(1);
                    Integer flightTimeCI0 = fpValCI0.get(1);
//                    Integer flightTimeCI100 = fpValCI100.get(1);
//                    Integer flightTimeCI700 = fpValCI700.get(1);
                    Integer bufferTime =  (topNetworkArc.dest_time - topNetworkArc.orig_time) - flightTimeCI30*60; //make ci time in seconds
                    if(bufferTime<0){
                        Integer flightTimeCI30_org = flightTimeCI30;
                        //flightTimeCI30 =  (topNetworkArc.dest_time-topNetworkArc.orig_time)/60;
                        //fpValCI30.set(1, flightTimeCI30) ;
                        //logger.info("buffer time is negative " + bufferTime / 60 + fpKeyCI30);
                        logger.info( "buffer is negative"+"/ "+"origin:"+(topNetworkArc.orig_ASQP)+"/ "+" "+"destin:"+(topNetworkArc.dest_ASQP)+"/ "+"fleet type:"+" "+topNetworkArc.airType+" " + "tail number:" + topNetworkArc.tailNum + "/ " + "scheduled:" + ((topNetworkArc.dest_time - topNetworkArc.orig_time) /60) +" "+"CI0:" + flightTimeCI0 + " " +"CI30:" + flightTimeCI30_org+"/ "+" "+"CI70:"
                                //+ flightTimeCI70 + " "
                              //  +"CI100:" + flightTimeCI100
                                //+ " "+"CI700:" + flightTimeCI700
                                +" "+"difference(sched-CI30):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI30_org)+"/ "
                                +" "+"difference(sched-CI0):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI0));
                             //  +" "+"difference(sched-CI70):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI70));
                                //+" "+"difference(sched-CI100):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI100));
                                //+" "+"difference(sched-CI700):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI700));
                    } else {
                        Integer flightTimeCI30_org = flightTimeCI30;
                       //logger.info("buffer time is positive " + bufferTime / 60 + " " + fpKeyCI30);
                       logger.info(  "buffer is positive"+" "+"origin:"+(topNetworkArc.orig_ASQP)+" "+"destin:"+(topNetworkArc.dest_ASQP)+" "+"fleet type:"+" "+topNetworkArc.airType+" "+"tail number:"+topNetworkArc.tailNum+"/ "+"scheduled:" + ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60) +"/ "+"CI0:" + flightTimeCI0 + "/ " +"CI30:" + flightTimeCI30_org+"/ "+"CI70:"
                               //+ flightTimeCI70 + " "
                                +"CI100:" //+ flightTimeCI100
                               //+ " "+"CI700:" + flightTimeCI700
                               +" "+"difference(sched-CI30):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI30_org)+"/ "
                               +" "+"difference(sched-CI0):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI0));
                               // +" " +"difference(sched-CI70):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI70));
                                //+" "+"difference(sched-CI100):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI100));
                               // +" "+"difference(sched-CI700):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI700));
                    }
                    List<Integer> fpVal = fpMap.get(fpKey);
                    Integer fuelBurn = fpVal.get(0);
                    Integer newFlightTime = fpVal.get(1);
                    Integer twistOffset =  (newFlightTime - flightTimeCI30); // twistOffset is in minutes
                    TopNetworkArc a1 = createArcCopy(arcList.get(i), 0, twistOffset, arcList.size(), ci, fuelBurn);
                    //a1.delay = 0;
                    a1.arrDelay = a1.delay+twistOffset;
                    arcList.add(a1);
                }
            }
            //shifting and twisting
            for (int k = interval; k <= maxWindow; k = k + interval) {
                TopNetworkArc a1 = createArcCopy(arcList.get(i), k, 0, arcList.size(), arcList.get(i).CI, arcList.get(i).fuelBurn);
                a1.delay = a1.delay+k;
                a1.arrDelay =a1.delay;
                //System.out.println("delay= " + a1.delay );
                arcList.add(a1); // adding the original shifted
                if(a1.dest_time - a1.orig_time >0){
                    longHaul++;
                    if(ciSet != null) {
                        for (Integer ci : ciSet) {
                            String fpKey = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + ci.toString();
                            String fpKeyCI30 = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + 30;
                            List<Integer> fpVal = fpMap.get(fpKey);
                            List<Integer> fpValCI30 = fpMap.get(fpKeyCI30);
                            Integer flightTimeCI30 = fpValCI30.get(1);
                            Integer bufferTime =  (topNetworkArc.dest_time - topNetworkArc.orig_time) - flightTimeCI30*60; //make ci time in seconds
                            if(bufferTime<0){
                                Integer flightTimeCI30_org = flightTimeCI30;
                                //flightTimeCI30 =  (topNetworkArc.dest_time-topNetworkArc.orig_time)/60;
                                //fpValCI30.set(1, flightTimeCI30) ;
                                //logger.debug("buffer time is negative " + bufferTime / 60 + fpKeyCI30);
                               // logger.debug("CI30:" + flightTimeCI30_org * 60 + " " + "scheduled:" + (topNetworkArc.dest_time - topNetworkArc.orig_time));
                            } else {
                                logger.debug("buffer time is positive " + bufferTime / 60 + " " + fpKeyCI30);
                            }
                            Integer fuelBurn = fpVal.get(0);
                            Integer newFlightTime = fpVal.get(1); // in minutes
                            Integer twistOffset =  (newFlightTime - flightTimeCI30); // twistOffset is in minutes
                            a1 = createArcCopy(arcList.get(i), k, twistOffset, arcList.size(), ci, fuelBurn);
                            a1.delay = a1.delay+k;
                            a1.arrDelay = a1.delay+twistOffset;
                            arcList.add(a1);
                        }
                    }
                }
            }
        }
        return arcList.size();
    }


    /*
     * This function create arc copy from original arc. The changes from
     * original arc would be made in orig_time, dest_time, and day by 5, 10, 15
     * minutes etc. It returns copyArc.
     * last position arc is the last position of arclist -NEW CHANGE: March/26/2015
     */
    //NEW CHANGE: March/26/2015: add parameter - lastPositionArc
    static TopNetworkArc createArcCopy(TopNetworkArc originalArc, int timeInMinutes, int blockChangeMin, int lastPositionArc, int ci, int fuelBurn) {
        TopNetworkArc copyArc = new TopNetworkArc();
        //NEW CHANGE: March/26/2015
        //current arcnumber of copyarc is the last position of arclist + 1
        copyArc.arcnumber = lastPositionArc+1;
        copyArc.originalArcNumber = originalArc.originalArcNumber;
        copyArc.index = originalArc.index;
        copyArc.flight_num = originalArc.flight_num;
        copyArc.orig_top_number = originalArc.orig_top_number;
        copyArc.dest_top_number = originalArc.dest_top_number;
        copyArc.orig_ASQP = originalArc.orig_ASQP;
        copyArc.dest_ASQP = originalArc.dest_ASQP;

        copyArc.orig_time = originalArc.orig_time + timeInMinutes*60; //orig_time is in seconds and timeInMinutes is is in minutes
        //copyArc.dest_time = originalArc.dest_time + timeInMinutes + blockChange;
        copyArc.dest_time = originalArc.dest_time + (timeInMinutes + blockChangeMin)*60; //dest_time is in seconds and timeInMinutes is is in minutes
        copyArc.haulType=originalArc.haulType; //short haul = 1, medium haul =2 , long haul = 3

        copyArc.flight_arc = originalArc.flight_arc;
        copyArc.count = originalArc.count;
        copyArc.airType = originalArc.airType; //added to incorporate aircraft info
        copyArc.tailNum = originalArc.tailNum;
        copyArc.CI = ci;
        copyArc.fuelBurn = fuelBurn;
        originalArc.numberOfCopies = originalArc.numberOfCopies + 1; //we need to keep track current number of copies

        return copyArc;

    }
    //NEW CHANGE: March/26/2015
	/*
	 * Rewritten populateNodes function that add nodes in nodeArray, which are end nodes of each arc in arcArrayList
	 */
    //public static void populateNodes(edu.illinois.iesys.network_ex.component.Node[] nodeArray, List <edu.illinois.iesys.network_ex.component.TopNetworkArc> arcArray){

    public static void populateNodes(List<Node> nodeList, List<TopNetworkArcContainer> arcContainers, String tailNumberOfNWa){
        for (int i = 0; i < arcContainers.size(); ++i){
            TopNetworkArc t = arcContainers.get(i).arc1;
            Node origin = new Node();

            origin.arcNumber = t.index; //added for ease of coding in cplex modeling assign index
            origin.copyNumber =arcContainers.get(i).copyNum; //added for ease of coding in cplex modeling
            origin.loc = t.orig_ASQP;
            origin.time = t.orig_time;

            origin.flight_tail = 1; // origin is a tail node
            //origin.outdegree = 1;
//            origin.outadjlist[origin.outdegree - 1] = t.arcnumber;
            origin.nodenum = t.orig_top_number;
            //nodeArray[t.orig_top_number] = origin;
            origin.aircraftTypeNode = t.airType; // getting aircraft type of arc to node
            origin.tailNumber = t.tailNum; // getting the tail number of arc to node
            origin.flagSn = 3; // it's not a supply nor demand node
            nodeList.add(origin);

            Node destination = new Node();
            destination.copyNumber = arcContainers.get(i).copyNum; //added for ease of coding in cplex modeling
            destination.arcNumber = t.index; //added for ease of coding in cplex modeling
            destination.loc = t.dest_ASQP;
            destination.time = t.dest_time;

            destination.flight_tail = 0; // destination is a head node
            //destination.outdegree = 0;
            destination.nodenum = t.dest_top_number;
            //nodeArray[t.dest_top_number] = destination; //this was missing - added April 14.
            destination.aircraftTypeNode = t.airType; // getting aircraft type of arc to node
            destination.tailNumber = t.tailNum; // getting the tail number of arc to node
            destination.flagSn = 3; // it's not a supply nor demand node
            nodeList.add(destination);

            /*if(t.isOriginOfNWA == 1 && t.tailNum.equals(tailNumberOfNWa)) {
                Node sn = new Node();
                sn.arcNumber =  t.originalArcNumber; //added for ease of coding in cplex modeling
                sn.loc = t.orig_ASQP;
                sn.time = 0;//t.orig_time - 30; // create node after 30 min for buffter time

                sn.flight_tail = 0; // we are delibrately making it a head node for creating connection arcs
                //sn.outdegree = 1;
//                sn.outadjlist[sn.outdegree - 1] = t.arcnumber;
                sn.nodenum = t.orig_top_number;
                //nodeArray[t.orig_top_number] = origin;
                sn.aircraftTypeNode = t.airType; // getting aircraft type of arc to node
                sn.tailNumber = t.tailNum; // getting the tail number of arc to node
                sn.flagSn = 1;
                origin.isSnNeighbor = true;
                nodeList.add(sn);
            }

            if(t.isDestinationOfNWA == 1 && t.tailNum.equals(tailNumberOfNWa)) {
                Node dn = new Node();
                dn.loc = t.dest_ASQP;
                dn.time = 80000000;//t.dest_time + 120; // create nodes after 2 hours for buffer time
                dn.arcNumber =  t.originalArcNumber;
                dn.flight_tail = 1; //// we are delibrately making it a tail node for creating connection arcs
                //dn.outdegree = 0;
                dn.nodenum = t.dest_top_number;
                //nodeArray[t.dest_top_number] = destination; //this was missing - added April 14.
                dn.aircraftTypeNode = t.airType; // getting aircraft type of arc to node
                dn.tailNumber = t.tailNum; // getting the tail number of arc to node
                dn.flagSn = 2; // it's not a supply nor demand node
                destination.isDnNeighbor = true;
                nodeList.add(dn);
            }*/

        }

    }

    public static void populateNodesDest(List<Node> nodeList, List<TopNetworkArc> dnArcs, String tailNumber) {
        for (TopNetworkArc arc: dnArcs) {
            Node dn = new Node();
            dn.arcNumber = arc.originalArcNumber;
            dn.nodenum = 0;
            dn.loc = arc.dest_ASQP;
            dn.time = 80000000;
            dn.aircraftTypeNode = arc.airType;
            dn.tailNumber = arc.tailNum;
            dn.flagSn = 2;
            if (dn.tailNumber.equals(tailNumber)) {
                nodeList.add(dn);
            }
        }
    }

    public static void populateNodesOrg(List<Node> nodeList, String snOrDn, String fileName, String tailNumber, String fileDir, Map config){
        FileReader fp = null;
        try {
            //fp = new FileReader("inputs"+ File.separator +"2days"+File.separator+ fileName);
            fp = new FileReader(fileDir+fileName);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
            BufferedReader br = new BufferedReader(fp);
            if(snOrDn.equals("sn")) {
                try {
                    String line1;
                    while ((line1  = br.readLine() )   != null) {
                        Node sn = new Node();
                        String[] temp = line1.trim().split("\\s*,\\s*");
                        sn.arcNumber = Integer.parseInt(temp[0]);
                        sn.nodenum = Integer.parseInt(temp[1]);
                        sn.loc = temp[3];
                        sn.time = 0;Integer.parseInt(temp[4]);
                        sn.aircraftTypeNode = temp[5];
                        sn.tailNumber = temp[6];
                        sn.flagSn = 1;
                        if (sn.tailNumber.equals(tailNumber)) {
                            nodeList.add(sn);
                        }
                    }

                } catch (IOException e) {
                    System.out.println("File opening error " + e);
                }
            } else if(snOrDn.equals("dn")) {
                try {
                    String line1;
                    while ((line1  = br.readLine() )   != null) {
                        Node dn = new Node();
                        String[] temp = line1.trim().split("\\s*,\\s*");
                        dn.arcNumber = Integer.parseInt(temp[0]);
                        dn.nodenum = Integer.parseInt(temp[1]);
                        dn.loc = temp[3];
                        dn.time = 80000000;
                        dn.aircraftTypeNode = temp[5];
                        dn.tailNumber = temp[6];
                        dn.flagSn = 2;
                        if (dn.tailNumber.equals(tailNumber)) {
                            nodeList.add(dn);
                        }
                    }

                } catch (IOException e) {
                    System.out.println("File opening error " + e);
                }

            }

    }
/*
    //connection arcs
    public static int populateConnectionArcsNew(List<Node> nodesList, List<TopConnectionArc> connectionArcList) {
        for (int i = 0; i < nodesList.size()-1; i++) {
            Node nodeOrigin = nodesList.get(i);
            if (nodeOrigin.flight_tail == 0)
            {
                for (int j = i + 1; j < nodesList.size(); j++)// check only these because topologically sorted
                {
                    Node nodeDest = nodesList.get(j);
                    if ((nodeDest.flight_tail == 1) && (nodeDest.loc.equals(nodeOrigin.loc))) {
                        int arcNumberOfNewArcCreated = createConnectionArcNew(i, j, connectionArcList, nodesList); //should return new arc number, updated (5/20/2015)
                        //nodesList.get(i).outdegree++; // Update the outdegree of the node
//                            nodesList.get(i).outadjlist[nodesList.get(i).outdegree - 1] = arcNumberOfNewArcCreated;// Creating adjacency list
                    }
                }
            }
        }

        return 1;
    }
*/

    //ground arcs
   public static int populateConnectionArcsNew(List<Node> nodesList, List<TopConnectionArc> connectionArcList) {
        for (int i = 0; i < nodesList.size()-1; i++) {
            Node nodeOrigin = nodesList.get(i);
            //if (nodeOrigin.flight_tail == 0)
            //{
                for (int j = i + 1; j < nodesList.size(); j++)// check only these because topologically sorted
                {
                    Node nodeDest = nodesList.get(j);
                    if ( (nodeDest.loc.equals(nodeOrigin.loc))) {
                        int arcNumberOfNewArcCreated = createConnectionArcNew(i, j, connectionArcList, nodesList); //should return new arc number, updated (5/20/2015)
                        break;
                        //nodesList.get(i).outdegree++; // Update the outdegree of the node
//                            nodesList.get(i).outadjlist[nodesList.get(i).outdegree - 1] = arcNumberOfNewArcCreated;// Creating adjacency list
                    }
                }
            //}
        }

        return 1;
    }

    /**
     * This function reads origin node, destination node, and create arc between these two nodes
     * @param origin The origin node
     * @param dest The destination node
     * @param arcList the list of groundArcs
     * @return
     */
    public static int createConnectionArcNew(int origin, int dest, List<TopConnectionArc> arcList, List<Node> nodesList) {
        //System.out.println("creating connection arc betwtween " + origin + " " + dest + " " + nodesList.get(origin).flagSn + " " + nodesList.get(dest).flagSn);
        TopConnectionArc tempArc = new TopConnectionArc();
        tempArc.arcnumber = arcList.size() + 1;
        tempArc.dest_top_number = dest; // node position in the top sorted list
        tempArc.orig_top_number = origin; // node position in the top sorted list

        arcList.add(tempArc);
        return tempArc.arcnumber;
    }

    //This function returns the ground arc number of which this node is org or destination depending on type parameter
    //updated (5/20/2015)
    public static List<Integer> getConnectionArcIndexNew(Node n, List<TopConnectionArc> listArcs, String orgOrDest){
        String loc = n.loc;
        List<Integer> listOfResults = new ArrayList<Integer>(); //empty list

        for(int i=0; i<listArcs.size(); i++){
            if((orgOrDest.equals("origin")) && (listArcs.get(i).orig_top_number  == n.nodenum ) ){
                listOfResults.add(listArcs.get(i).arcnumber);

            } else if ((orgOrDest.equals("dest")) && (listArcs.get(i).dest_top_number == n.nodenum) ){
                listOfResults.add(listArcs.get(i).arcnumber);
            }

        }
        return listOfResults ;
    }


    //This function returns the ground arc number of which this node is org or destination depending on type parameter
    //updated (5/20/2015)
    public static List<Integer> getConnectionArcIndexFromMap(Node n, List<TopConnectionArc> listArcs, Map<Integer, List<Integer>> lookupMap){
        List result = lookupMap.get(n.nodenum);
        if (result != null) {
            return result;
        } else {
            return new ArrayList<Integer>();
        }
    }


    public static void writeFlightPlan(List <TopNetworkArc> networkArcList){

        File fout = new File("out.txt");

        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(fout);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(fos));

        for(TopNetworkArc narc:networkArcList) {
            try {
                //bw.write(narc.flight_num + narc.orig_ASQP + narc.dest_ASQP + " " +narc.airType + " " +"CI" + Integer.toString(narc.CI) + " " + Integer.toString(narc.dest_time - narc.orig_time)  +" " +Integer.toString(narc.fuelBurn));
                bw.write(narc.originalArcNumber + " " + narc.orig_ASQP + "_"+ narc.dest_ASQP + "_" +narc.airType + " " +"CI"
                        + Integer.toString(narc.CI) + " " + Integer.toString(narc.dest_time - narc.orig_time) +" " + narc.dest_time  + " " +narc.orig_time +" " +narc.fuelBurn );
            } catch (IOException e) {
                e.printStackTrace();
            }
            try {
                bw.newLine();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        try {
            bw.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    public static Map<String, SortedSet<Integer>> getCiMap() {
        logger.info("Creating CIMap");
        Map<String, SortedSet<Integer>> ciMap = new HashMap<>();
        FileReader nfp = null;
        try {

            nfp = new FileReader("inputs"+ File.separator +"2days"+File.separator+"MD90_marla.csv"); //local
           //nfp = new FileReader("MD88_marla.csv"); //server
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }
        BufferedReader nbr = new BufferedReader(nfp);

        try {
            String line1 = null;
            while ((line1 = nbr.readLine()) != null) {
                //origin, destination, fleet type, schedule time, ci0time, ci30time, ci70time, ci100time, ci700time, ci0fuel, ci30fuel, ci70fuel, ci100fuel, ci700fuel
                String[] temp = line1.trim().split("\\s*,\\s*");

                String org = temp[0];
                String dest = temp[1];
                String ftype = temp[2];
                String ci0Time = temp[3];
                String ci30Time = temp[4];
                String ci70Time = temp[5];
                String ci100Time = temp[6];
                String ci700Time = temp[7];
                String fuel0 = temp[8];
                String fuel30 = temp[9];
                String fuel70 = temp[10];
                String fuel100 = temp[11];
                String fuel700 = temp[12];

                String ciKey = temp[0] + temp[1] + temp[2]; //origin + destination + fleet type
                String fpKey0 = temp[0] + temp[1] + temp[2] + "CI0";
                String fpKey30 = temp[0] + temp[1] + temp[2] + "CI30";
                String fpKey70 = temp[0] + temp[1] + temp[2] + "CI70";
                String fpKey100 = temp[0] + temp[1] + temp[2] + "CI100";
                String fpKey700 = temp[0] + temp[1] + temp[2] + "CI700";

                SortedSet<Integer> a = ciMap.get(ciKey);
                if (a == null) {
                    SortedSet<Integer> b = new TreeSet<Integer>();
                    b.add(0);
                    b.add(30);
                    b.add(70);
                    b.add(100);
                    b.add(700);
                    ciMap.put(ciKey, b);
                }
            }
        } catch (Exception e ) {
            e.printStackTrace();
        }
        return ciMap;
    }

    public static Map<String, List<Integer>> getFPMap() {
        logger.info("Creating FPMap");

        //Open and read that file
        Map<String, List<Integer>> fpMap = new HashMap<>();
        //read lines
        //create keys and values
        FileReader nfp = null;
        try {

            nfp = new FileReader("inputs"+ File.separator +"2days"+File.separator+"MD90_marla.csv"); //local
            //nfp = new FileReader("MD88_marla.csv"); //server
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }
        BufferedReader nbr = new BufferedReader(nfp);

        String line1 = null;

        try {
            while ((line1 = nbr.readLine()) != null) {
                //origin, destination, fleet type, schedule time, ci0time, ci30time, ci70time, ci100time, ci700time, ci0fuel, ci30fuel, ci70fuel, ci100fuel, ci700fuel
                String[] temp = line1.trim().split("\\s*,\\s*");

                String org = temp[0];
                String dest = temp[1];
                String ftype = temp[2];
                String ci0Time = temp[3];
                String ci30Time = temp[4];
                String ci70Time = temp[5];
                String ci100Time = temp[6];
                String ci700Time = temp[7];
                String fuel0 = temp[8];
                String fuel30 = temp[9];
                String fuel70 = temp[10];
                String fuel100 = temp[11];
                String fuel700 = temp[12];


                String ciKey = temp[0] + temp[1] + temp[2]; //origin + destination + fleet type
                String fpKey0 = temp[0] + temp[1] + temp[2] + "CI0";
                String fpKey30 = temp[0] + temp[1] + temp[2] + "CI30";
                String fpKey70 = temp[0] + temp[1] + temp[2] + "CI70";
                String fpKey100 = temp[0] + temp[1] + temp[2] + "CI100";
                String fpKey700 = temp[0] + temp[1] + temp[2] + "CI700";

                List<Integer> fuelBurnFlightTime = fpMap.get(fpKey0);
                if (fuelBurnFlightTime == null) {
                    List<Integer> fuelBurnFlightTimeNew = new ArrayList<Integer>();
                    fuelBurnFlightTimeNew.add(Integer.parseInt(fuel0));
                    fuelBurnFlightTimeNew.add(Integer.parseInt(ci0Time));
                    fpMap.put(fpKey0, fuelBurnFlightTimeNew);
                }

                fuelBurnFlightTime = fpMap.get(fpKey30);
                if (fuelBurnFlightTime == null) {
                    List<Integer> fuelBurnFlightTimeNew = new ArrayList<Integer>();
                    fuelBurnFlightTimeNew.add(Integer.parseInt(fuel30));
                    fuelBurnFlightTimeNew.add(Integer.parseInt(ci30Time));
                    fpMap.put(fpKey30, fuelBurnFlightTimeNew);
                }
                fuelBurnFlightTime = fpMap.get(fpKey70);
                if (fuelBurnFlightTime == null) {
                    List<Integer> fuelBurnFlightTimeNew = new ArrayList<Integer>();
                    fuelBurnFlightTimeNew.add(Integer.parseInt(fuel70));
                    fuelBurnFlightTimeNew.add(Integer.parseInt(ci70Time));
                    fpMap.put(fpKey70, fuelBurnFlightTimeNew);
                }
                fuelBurnFlightTime = fpMap.get(fpKey100);
                if (fuelBurnFlightTime == null) {
                    List<Integer> fuelBurnFlightTimeNew = new ArrayList<Integer>();
                    fuelBurnFlightTimeNew.add(Integer.parseInt(fuel100));
                    fuelBurnFlightTimeNew.add(Integer.parseInt(ci100Time));
                    fpMap.put(fpKey100, fuelBurnFlightTimeNew);
                }
                fuelBurnFlightTime = fpMap.get(fpKey700);
                if (fuelBurnFlightTime == null) {
                    List<Integer> fuelBurnFlightTimeNew = new ArrayList<Integer>();
                    fuelBurnFlightTimeNew.add(Integer.parseInt(fuel700));
                    fuelBurnFlightTimeNew.add(Integer.parseInt(ci700Time));
                    fpMap.put(fpKey700, fuelBurnFlightTimeNew);
                }

                //System.out.println(fpKey);
                //System.out.println("fpKey:"+fpKey +" "+"fpValue"+fpMap.get(fpKey));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return fpMap;
    }



    /**
     * This function will take in a map and an arc and check if the arc tail number is already in the map
     * if it is there then it will update it else it will add a new entry.
     */
    public static void populateMapForDnInput(Map<String, TopNetworkArc> arcMap, TopNetworkArc arc) {
        String tailNumber = arc.tailNum;
        TopNetworkArc result = arcMap.get(tailNumber);
        if (result == null ) {//first time no entry
            arcMap.put(tailNumber, arc);
        } else if (result.dest_time < arc.dest_time) {
            arcMap.put(tailNumber, arc);
        }
    }


}