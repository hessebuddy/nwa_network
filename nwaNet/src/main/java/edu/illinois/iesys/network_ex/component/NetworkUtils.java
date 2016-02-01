package edu.illinois.iesys.network_ex.component;

import edu.illinois.iesys.network_ex.component.Node;
import ilog.cplex.IloCplex;

import java.io.*;
import java.util.*;

public class NetworkUtils {
    NetworkForDisruption network0;

	/*
	 * This function takes in source Flight leg as first parameter and arc as
	 * second parameter and creates the arc from the flight leg
	 */

    public static int copyFlightLeg(TopNetworkFlightLeg F1, TopNetworkArc arc, Map<String, List<Integer>> fpMap) {
        int l;
        arc.arcnumber = F1.FlightLinkID;
        arc.originalArcNumber = F1.FlightLinkID;
        arc.day = F1.day;
        arc.flight_num = F1.f_num;
        arc.orig_top_number = F1.org_num;
        arc.dest_top_number = F1.des_num;
        arc.orig_ASQP = F1.org;
        arc.dest_ASQP = F1.des;
        arc.orig_time = F1.dept_t ;// already relative time + (F1.day - 1) * 1440;
        if (F1.arrv_t < F1.dept_t)
            l = 1;
        else
            l = 0;
        arc.dest_time = F1.arrv_t; //already relative time + (F1.day - 1 + l) * 1440;
        arc.flight_arc = 1;
        arc.count = 0;
        arc.distance = F1.distance;
        arc.airType = F1.aircraft; //added to incorporate aircraft info
        arc.tailNum = F1.tail_num;
        arc.CI = 0; // Cost Index for original flight leg is set to 0
        // added September/17/2016
        arc.isDestinationOfNWA =  F1.isDestinationOfTImeNet;
        arc.isOriginOfNWA = F1.isOriginOfTimeNet;
        String fpKey = arc.orig_ASQP.trim() + arc.dest_ASQP.trim() + arc.airType.trim() + "CI"+arc.CI;
        List<Integer> fpVal = fpMap.get(fpKey);
        if (fpVal == null) {
            System.out.println("This is missing from the second file " + arc.orig_ASQP + "_" + arc.dest_ASQP + "_" + arc.airType + "_" + arc.CI);
            arc.fuelBurn = 0;
            arc.delay =0;
        } else {
            Integer fuelBurn = fpVal.get(0);
            System.out.println("The fuel burnt for ciO " + fuelBurn);
            arc.fuelBurn = fuelBurn;
            arc.delay =0;
        }
        return 1;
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
                    //System.out.println(fpKey + "coming here");
                    List<Integer> fpVal = fpMap.get(fpKey);
                    Integer fuelBurn = fpVal.get(0);
                    Integer newFlightTime = fpVal.get(1);
                    Integer twistOffset = newFlightTime - (topNetworkArc.dest_time - topNetworkArc.orig_time);
                    TopNetworkArc a1 = createArcCopy(arcList.get(i), 0, twistOffset, arcList.size(), ci, fuelBurn);
                    arcList.add(a1);
                }
            }
            //shifting and twisting
            for (int k = interval; k <= maxWindow; k = k + interval) {
                TopNetworkArc a1 = createArcCopy(arcList.get(i), k, 0, arcList.size(), arcList.get(i).CI, arcList.get(i).fuelBurn);
                a1.delay = k*100;
                arcList.add(a1); // adding the original shifted
                if(a1.dest_time - a1.orig_time > 0){
                    longHaul++;
                    if(ciSet != null) {
                        for (Integer ci : ciSet) {
                            String fpKey = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + ci.toString();
                            List<Integer> fpVal = fpMap.get(fpKey);
                            Integer fuelBurn = fpVal.get(0);
                            Integer newFlightTime = fpVal.get(1);
                    /*    if (topNetworkArc.flight_num == 67) {
                            System.out.println("new flight " + Integer.toString(newFlightTime-(topNetworkArc.dest_time - topNetworkArc.orig_time )));
                        }*/
                            a1 = createArcCopy(arcList.get(i), k, newFlightTime - (topNetworkArc.dest_time - topNetworkArc.orig_time), arcList.size(), ci, fuelBurn);
                            a1.delay = k*100;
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
    static TopNetworkArc createArcCopy(TopNetworkArc originalArc, int timeInMinutes, int blockChange, int lastPositionArc, int ci, int fuelBurn) {
        TopNetworkArc copyArc = new TopNetworkArc();
        //NEW CHANGE: March/26/2015
        //current arcnumber of copyarc is the last position of arclist + 1
        copyArc.arcnumber = lastPositionArc+1;
        copyArc.originalArcNumber = originalArc.originalArcNumber;
        copyArc.flight_num = originalArc.flight_num;
        copyArc.orig_top_number = originalArc.orig_top_number;
        copyArc.dest_top_number = originalArc.dest_top_number;
        copyArc.orig_ASQP = originalArc.orig_ASQP;
        copyArc.dest_ASQP = originalArc.dest_ASQP;

        copyArc.orig_time = originalArc.orig_time + timeInMinutes;
        //copyArc.dest_time = originalArc.dest_time + timeInMinutes + blockChange;
        copyArc.dest_time = originalArc.dest_time + timeInMinutes + blockChange;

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

            origin.arcNumber = t.originalArcNumber; //added for ease of coding in cplex modeling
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
            destination.arcNumber = t.originalArcNumber; //added for ease of coding in cplex modeling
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

            if(t.isOriginOfNWA == 1 && t.tailNum.equals(tailNumberOfNWa)) {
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
            }

        }

    }


    // This function creates connection Arcs, which will be called in main function after creating all the copied arcs and nodes
    // Going through for all nodes and their next node(in time-wise)
    public static int populateConnectionArcs(List<Node> nodesList, List<TopNetworkArc> connectionArcList) {
        for (int i = 0; i < nodesList.size(); i++) {
            Node nodeOrigin = nodesList.get(i);
            if (nodeOrigin.flight_tail == 0) //if it is a head node
            {
                for (int j = i + 1; j < nodesList.size(); j++)// check only these because topologically sorted
                {
                    Node nodeDest = nodesList.get(j);
                    if ((nodeDest.flight_tail == 1) && (nodeDest.loc.equals(nodeOrigin.loc))) { //if tail node on the same loc we create a connection arc
                        int arcNumberOfNewArcCreated = createConnectionArc(i, j, connectionArcList, nodesList); //should return new arc number, updated (5/20/2015)
                        //nodesList.get(i).outdegree++; // Update the outdegree of the node
//                            nodesList.get(i).outadjlist[nodesList.get(i).outdegree - 1] = arcNumberOfNewArcCreated;// Creating adjacency list
                    }
                }
            }
        }

        return 1;
    }

    public static int populateConnectionArcsNew(List<Node> nodesList, List<TopConnectionArc> connectionArcList) {
        for (int i = 0; i < nodesList.size(); i++) {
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

    /**
     * This function reads origin node, destination node, and create arc between these two nodes
     * @param origin The origin node
     * @param dest The destination node
     * @param arcList the list of groundArcs
     * @return
     */
    public static int createConnectionArc(int origin, int dest, List<TopNetworkArc> arcList, List<Node> nodesList) {
        //System.out.println("creating connection arc betwtween " + origin + " " + dest + " " + nodesList.get(origin).flagSn + " " + nodesList.get(dest).flagSn);
        TopNetworkArc tempArc = new TopNetworkArc();
        tempArc.arcnumber = arcList.size() + 1;
        tempArc.day = 9999;
        tempArc.tailNum = nodesList.get(origin).tailNumber;
        tempArc.dest_ASQP = nodesList.get(dest).loc;
        tempArc.dest_time = nodesList.get(dest).time;
        tempArc.dest_top_number = dest; // node position in the top sorted list
        tempArc.flight_arc = 0;
        tempArc.flight_num = 9999;
        tempArc.orig_ASQP = nodesList.get(origin).loc;
        tempArc.orig_time = nodesList.get(origin).time;
        tempArc.orig_top_number = origin; // node position in the top sorted list
        tempArc.count = 0;
        arcList.add(tempArc);
        return tempArc.arcnumber;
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
    public static List<Integer> getConnectionArcIndex(Node n, List<TopNetworkArc> listArcs, String orgOrDest){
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
}