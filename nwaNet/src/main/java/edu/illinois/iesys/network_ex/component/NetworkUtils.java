package edu.illinois.iesys.network_ex.component;

import org.apache.log4j.Logger;
import org.jgrapht.Graph;
import org.jgrapht.ListenableGraph;
import org.jgrapht.graph.DefaultEdge;

import java.io.*;
import java.util.*;

public class NetworkUtils {
    private static Logger logger = Logger.getLogger(NetworkUtils.class);

    static class ArcEdge
            extends
            DefaultEdge
    {
        private String label;

        /**
         * Constructs a relationship edge
         *
         * @param label the label of the new edge.
         *
         */
        public ArcEdge(String label)
        {
            this.label = label;
        }

        /**
         * Gets the label associated with this edge.
         *
         * @return edge label
         */
        public String getLabel()
        {
            return label;
        }

        @Override
        public String toString()
        {
            return label;
        }
    }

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

        arc.orig_time = F1.dept_t + (int) (F1.delay1) *60;// origin time in seconds
        arc.orig_time_planned = F1.dept_t;//+ (int) (F1.delay1) *60;
        arc.origTimeOfOriginalArc = F1.dept_t;

        if (F1.arrv_t < F1.dept_t)
            l = 1;
        else
            l = 0;
        arc.dest_time = arc.orig_time + (F1.arrv_t-F1.dept_t); //origin time + flight time
        arc.destTimeofOriginalArc = arc.dest_time;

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
        arc.CI = 30; // Cost Index for original flight leg is set to 30
        // added September/17/2016
        arc.isDestinationOfNWA =  F1.isDestinationOfTImeNet;
        arc.isOriginOfNWA = F1.isOriginOfTimeNet;
        String fpKey = arc.orig_ASQP.trim() + arc.dest_ASQP.trim() + arc.airType.trim() + "CI"+arc.CI;
        List<Integer> fpVal = fpMap.get(fpKey);
        arc.delay = (int) F1.delay1;  //if we put arc.delay = 0; then only departure holding will be counted as delay cost, not the initial delay
        arc.arrDelay = (int) F1.delay1;
        if (fpVal == null) {
            arc.fuelBurn = 0;
            return false;
        } else {
            Integer fuelBurn = fpVal.get(0);
            arc.fuelBurn = fuelBurn;
        }
        return true;
    }


    /* This part has been modified from last version of code capturing change of block time
     * For each interval within the max window, it will create copy of arc.
     * bInterval is the interval for expanding or shrinking block times
     * positive values means increasing block time
     * negative is reducing
     */
    public static int createNewArcs(List<TopNetworkArc> arcList, int maxWindow, int interval, Map<String, SortedSet<Integer>> ciMap,
                                    Map<String, List<Integer>> fpMap, int interTime1, int equationNumber) {
        int numberArcs = arcList.size();
        int longHaul = 0;

        for (int i = 0; i < numberArcs; i++) {
            TopNetworkArc topNetworkArc = arcList.get(i);
            String ciKey = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim();
            Set<Integer> ciSet = ciMap.get(ciKey);


            if((equationNumber >= 7 ) && (topNetworkArc.origTimeOfOriginalArc > interTime1))
            {
                ciSet = null;
            }

            if(topNetworkArc.origTimeOfOriginalArc > interTime1)
            {
                //maxWindow=interMaxwin; //diff max windows will not work in the current implementation
            }

            //This for loop is added to create arc copy for block intervals from the zero shifting of interval
            //twisting the first arc copy (original)

            if(ciSet != null) {
                for (Integer ci : ciSet) {
                    String fpKey = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + ci.toString();
                    //getting CI 30 value
                    String fpKeyCI30 = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + 30;
                    String fpKeyCI0 = topNetworkArc.orig_ASQP.trim() + topNetworkArc.dest_ASQP.trim() + topNetworkArc.airType.trim() + "CI" + 0;
                    List<Integer> fpValCI30 = fpMap.get(fpKeyCI30);
                    List<Integer> fpValCI0 = fpMap.get(fpKeyCI0);

                    Integer flightTimeCI30 = fpValCI30.get(1);
                    //
                    Integer flightTimeCI0 = fpValCI0.get(1);
//
                    Integer bufferTime =  (topNetworkArc.dest_time - topNetworkArc.orig_time) - flightTimeCI30*60; //make ci time in seconds
                    if(bufferTime<0){
                        Integer flightTimeCI30_org = flightTimeCI30;
                        logger.debug( "buffer is negative"+"/ "+"origin:"+(topNetworkArc.orig_ASQP)+"/ "+" "+"destin:"+(topNetworkArc.dest_ASQP)+"/ "+"fleet type:"+" "+topNetworkArc.airType+" " + "tail number:" + topNetworkArc.tailNum + "/ " + "scheduled:" + ((topNetworkArc.dest_time - topNetworkArc.orig_time) /60) +" "+"CI0:" + flightTimeCI0 + " " +"CI30:" + flightTimeCI30_org+"/ "+" "+"CI70:"
                                +" "+"difference(sched-CI30):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI30_org)+"/ "
                                +" "+"difference(sched-CI0):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI0));
                    } else {
                        Integer flightTimeCI30_org = flightTimeCI30;
                        logger.debug(  "buffer is positive"+" "+"origin:"+(topNetworkArc.orig_ASQP)+" "+"destin:"+(topNetworkArc.dest_ASQP)+" "+"fleet type:"+" "+topNetworkArc.airType+" "+"tail number:"+topNetworkArc.tailNum+"/ "+"scheduled:" + ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60) +"/ "+"CI0:" + flightTimeCI0 + "/ " +"CI30:" + flightTimeCI30_org+"/ "+"CI70:"
                                +"CI100:"
                                +" "+"difference(sched-CI30):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI30_org)+"/ "
                                +" "+"difference(sched-CI0):"+ ((topNetworkArc.dest_time - topNetworkArc.orig_time)/60-flightTimeCI0));
                    }
                    List<Integer> fpVal = fpMap.get(fpKey);
                    Integer fuelBurn = fpVal.get(0);
                    Integer newFlightTime = fpVal.get(1);
                    Integer twistOffset =  (newFlightTime - flightTimeCI30); // twistOffset is in minutes
                    TopNetworkArc a1 = createArcCopy(arcList.get(i), 0, twistOffset, arcList.size(), ci, fuelBurn);
                    a1.arrDelay = a1.delay+twistOffset;
                    arcList.add(a1);
                    logger.debug("departure delay" + " of " + a1.tailNum + " is " + a1.delay);
                    logger.debug("arrival delay" + " of " + a1.tailNum + " is " + a1.arrDelay);
                }
            }
            //shifting and twisting
            for (int k = interval; k <= maxWindow; k = k + interval) {
                TopNetworkArc a1 = createArcCopy(arcList.get(i), k, 0, arcList.size(), arcList.get(i).CI, arcList.get(i).fuelBurn);
                a1.delay = a1.delay+k;
                a1.arrDelay =a1.delay;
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
                            } else {
                                logger.debug("buffer time is positive " + bufferTime / 60 + " " + fpKeyCI30);
                            }
                            Integer fuelBurn = fpVal.get(0);
                            Integer newFlightTime = fpVal.get(1); // in minutes
                            Integer twistOffset =  (newFlightTime - flightTimeCI30); // twistOffset is in minutes
                            a1 = createArcCopy(arcList.get(i), k, twistOffset, arcList.size(), ci, fuelBurn);
                            a1.delay = a1.delay+k;
                            a1.arrDelay = a1.delay+twistOffset;
                            logger.debug("departure delay" + " of " + a1.tailNum + " is " + a1.delay);
                            logger.debug("arrival delay" + " of " + a1.tailNum + " is " + a1.arrDelay);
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
        copyArc.arcnumber = lastPositionArc+1;
        copyArc.originalArcNumber = originalArc.originalArcNumber;
        copyArc.index = originalArc.index;
        copyArc.flight_num = originalArc.flight_num;
        copyArc.orig_top_number = originalArc.orig_top_number;
        copyArc.dest_top_number = originalArc.dest_top_number;
        copyArc.orig_ASQP = originalArc.orig_ASQP;
        copyArc.dest_ASQP = originalArc.dest_ASQP;

        copyArc.orig_time = originalArc.orig_time + timeInMinutes*60; //orig_time is in seconds and timeInMinutes is is in minutes
        copyArc.orig_time_planned = originalArc.orig_time_planned + timeInMinutes*60; //updated
        copyArc.dest_time = originalArc.dest_time + (timeInMinutes + blockChangeMin)*60; //dest_time is in seconds and timeInMinutes is is in minutes
        copyArc.haulType=originalArc.haulType; //short haul = 1, medium haul =2 , long haul = 3

        copyArc.flight_arc = originalArc.flight_arc;
        copyArc.count = originalArc.count;
        copyArc.airType = originalArc.airType; //added to incorporate aircraft info
        copyArc.tailNum = originalArc.tailNum;
        copyArc.CI = ci;
        copyArc.fuelBurn = fuelBurn;
        copyArc.origTimeOfOriginalArc = originalArc.origTimeOfOriginalArc;
        copyArc.destTimeofOriginalArc = originalArc.destTimeofOriginalArc;
        copyArc.delay = originalArc.delay;
        copyArc.arrDelay = originalArc.arrDelay;
        originalArc.numberOfCopies = originalArc.numberOfCopies + 1; //we need to keep track current number of copies

        return copyArc;

    }


    public static void addToGraph(Graph<Vertex, DefaultEdge> g, Node origin, Node destination, String label) {

        Vertex org = new Vertex(origin.time, origin.loc, origin.tailNumber, origin.flagSn);
        Vertex dst = new Vertex(destination.time, destination.loc, destination.tailNumber, destination.flagSn);
        g.addVertex(org);
        g.addVertex(dst);

        g.addEdge(org,dst, new ArcEdge(label));

    }

    //NEW CHANGE: March/26/2015
    /*
     * Rewritten populateNodes function that add nodes in nodeArray, which are end nodes of each arc in arcArrayList
     */
    //public static void populateNodes(edu.illinois.iesys.network_ex.component.Node[] nodeArray, List <edu.illinois.iesys.network_ex.component.TopNetworkArc> arcArray){

    public static void populateNodes(List<Node> nodeList,
                                     List<TopNetworkArcContainer> arcContainers,
                                     Integer firstArcAfterT1Number,
                                     String nwaTail, Map<String, Integer> lastArcBeforeT1ForAllTail,
                                     Graph<Vertex, DefaultEdge> g, int interTime1){
        for (int i = 0; i < arcContainers.size(); ++i){
            TopNetworkArc t = arcContainers.get(i).arc1;
            Node origin = new Node();

            origin.arcNumber = t.index; //added for ease of coding in cplex modeling assign index
            origin.copyNumber =arcContainers.get(i).copyNum; //added for ease of coding in cplex modeling
            origin.loc = t.orig_ASQP;
            origin.time = t.orig_time;

            origin.flight_tail = 1; // origin is a tail node
            origin.nodenum = t.orig_top_number;
            origin.aircraftTypeNode = t.airType; // getting aircraft type of arc to node
            origin.tailNumber = t.tailNum; // getting the tail number of arc to node
            origin.flagSn = 3; // it's not a supply nor demand node
            origin.tailNWA = nwaTail;
            nodeList.add(origin);

            Node destination = new Node();
            destination.copyNumber = arcContainers.get(i).copyNum; //added for ease of coding in cplex modeling
            destination.arcNumber = t.index; //added for ease of coding in cplex modeling
            destination.loc = t.dest_ASQP;
            destination.time = t.dest_time;
            destination.tailNWA = nwaTail;

            destination.flight_tail = 0; // destination is a head node
            destination.nodenum = t.dest_top_number;
            destination.aircraftTypeNode = t.airType; // getting aircraft type of arc to node
            destination.tailNumber = t.tailNum; // getting the tail number of arc to node
            destination.flagSn = 3; // it's not a supply nor demand node

            if (t.origTimeOfOriginalArc > interTime1) {
                origin.isAfterT1 = true;
                destination.isAfterT1 = true;
            }

            addToGraph(g,origin,destination,"");



            if (lastArcBeforeT1ForAllTail.get(origin.loc + "-" + origin.tailNumber) != null
                    && t.index == lastArcBeforeT1ForAllTail.get(origin.loc + "-" + origin.tailNumber)) {
                origin.isLastAtThisLocationBeforeT1 = true;
            }


            if (lastArcBeforeT1ForAllTail.get(destination.loc + "-" + destination.tailNumber) != null
                    && t.index == lastArcBeforeT1ForAllTail.get(destination.loc + "-" + destination.tailNumber)) {
                destination.isLastAtThisLocationBeforeT1 = true;
            }

            if (t.index == firstArcAfterT1Number) {
                origin.isFirstAfterT1Unique = true;
            }

            if (arcContainers.get(i).isSpecificToThisNWAAfterT1) {
                origin.nodeOfSameTailAfterT1 = true;
                destination.nodeOfSameTailAfterT1 = true;
            }


            /*if (lastArcBeforeT1.get(arcContainers.get(i).arc1.tailNum) != null
                    && destination.copyNumber == lastArcBeforeT1.get(arcContainers.get(i).arc1.tailNum)) {
                destination.isLastBeforeT1 = true;
            }*/
            /*if (firstArcAfterT1.get(arcContainers.get(i).arc1.tailNum) != null &&
                    origin.copyNumber == firstArcAfterT1.get(arcContainers.get(i).arc1.tailNum)) {
                origin.isFirstAfterT1 = true;
            }*/
            nodeList.add(destination);
        }

    }

    public static void populateNodesDest(List<Node> nodeList, List<TopNetworkArc> dnArcs, String tailNumber, Set<String> originSet) {
        for (TopNetworkArc arc: dnArcs) {
            Node dn = new Node();
            dn.arcNumber = arc.index;
            dn.nodenum = 0;
            dn.loc = arc.dest_ASQP;
            dn.time = 80000000;
            dn.aircraftTypeNode = arc.airType;
            dn.tailNumber = arc.tailNum;
            dn.flagSn = 2;
            if (dn.tailNumber.equals(tailNumber) && originSet.contains(tailNumber)) {
                logger.info("Creating destination node for " + dn.loc + " for time " + dn.time + " for tail " + dn.tailNumber);
                nodeList.add(dn);
            }
        }
    }

    public static Set<String> populateNodesOrg(List<Node> nodeList, String tailNumber, List<String> snFileLines,
                                               Map<String, Integer> originListMap, Map<String, String> configMap) {
        Set<String> snTails = new HashSet<>();
        for(String line1: snFileLines) {
            Node sn = new Node();
            String[] temp = line1.trim().split("\\s*,\\s*");
            sn.arcNumber = Integer.parseInt(temp[0]);
            sn.nodenum = Integer.parseInt(temp[2]);
            sn.loc = temp[3];
            sn.time =Integer.parseInt(temp[4]);
            sn.aircraftTypeNode = temp[5];
            sn.tailNumber = temp[6];
            sn.flagSn = 1;
            if (sn.tailNumber.equals(tailNumber)) {
                snTails.add(tailNumber);
                logger.info("Creating origin node for " + sn.loc + " for time " + sn.time + " for tail " + sn.tailNumber);
                nodeList.add(sn);
            }

        }
        return snTails;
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
    public static int populateConnectionArcsNewFor6(List<Node> nodesList,
                                                    List<TopConnectionArc> connectionArcList, ListenableGraph<Vertex, DefaultEdge> g) {
        for (int i = 0; i < nodesList.size()-1; i++) {
            Node nodeOrigin = nodesList.get(i);
            for (int j = i + 1; j < nodesList.size(); j++)// check only these because topologically sorted
            {
                Node nodeDest = nodesList.get(j);
                if ( (nodeDest.loc.equals(nodeOrigin.loc))) {
                    int arcNumberOfNewArcCreated = createConnectionArcNew(i, j, connectionArcList); //should return new arc number, updated (5/20/2015)
                    addToGraph(g, nodeOrigin, nodeDest, "c");
                    break;
                }
            }
        }
        return 1;
    }

    public static int populateConnectionArcsNewFor78(List<Node> nodesList,
                                                     List<TopConnectionArc> connectionArcList,
                                                     Integer interTime1, String tailNWA, ListenableGraph<Vertex, DefaultEdge> g) {
        for (int i = 0; i < nodesList.size()-1; i++) {
            Node nodeOrigin = nodesList.get(i);
            boolean formedConnectionSn = false;
            for (int j = i + 1; j < nodesList.size(); j++)// check only these because topologically sorted
            {
                Node nodeDest = nodesList.get(j);
                if ( (nodeDest.loc.equals(nodeOrigin.loc))) {
                    if ((nodeOrigin.flagSn ==3 && nodeDest.flagSn == 3 ) // both are intermediate nodes
                            && ((nodeOrigin.nodeOfSameTailAfterT1 == false //first is before T1
                            && nodeDest.nodeOfSameTailAfterT1 == true)
                            || (nodeOrigin.nodeOfSameTailAfterT1 == true //second is before T1
                            && nodeDest.nodeOfSameTailAfterT1 == false))) { //first is after T1
                        if(tailNWA.equals("NDALA320041") && nodeOrigin.tailNumber.equals("NDALA320041"))
                            logger.debug("DLLED " + nodeOrigin.arcNumber + " " + nodeOrigin.time
                                + " " + nodeOrigin.loc + " " + nodeOrigin.tailNumber + " "
                                + nodeDest.time + " " + nodeDest.loc + " " + + nodeDest.arcNumber + " "
                                + nodeDest.tailNumber + " "  + nodeOrigin.nodeOfSameTailAfterT1
                        + " " + nodeDest.nodeOfSameTailAfterT1 + " " + nodeOrigin.nodenum + " " + nodeDest.nodenum);
                        continue;
                    }

                    if (nodeOrigin.flagSn ==3 // is intermediate node
                            && (nodeOrigin.isLastAtThisLocationBeforeT1)
                            && nodeDest.isLastAtThisLocationBeforeT1
                            && nodeDest.tailNumber.equals(nodeOrigin.tailNumber)) { //last before T1 don't make any connection
                        // with anyother
                        logger.debug("DFDFDFf " + nodeOrigin.arcNumber + " " + nodeOrigin.time
                                + " " + nodeOrigin.loc + " " + nodeOrigin.tailNumber + " "
                                + nodeDest.time + " " + nodeDest.loc + " " + + nodeDest.arcNumber + " "
                                + nodeDest.tailNumber + " "  + nodeOrigin.nodeOfSameTailAfterT1
                                + " " + nodeDest.nodeOfSameTailAfterT1 + " " + nodeOrigin.nodenum + " " + nodeDest.nodenum);
                        continue;
                    }

                    if (nodeOrigin.flagSn ==3 // is intermediate node
                            && (!nodeOrigin.isAfterT1)
                            && nodeDest.isAfterT1) { //last before T1 don't make any connection
                        // with anyother
                        logger.debug("DFDFDFf " + nodeOrigin.arcNumber + " " + nodeOrigin.time
                                + " " + nodeOrigin.loc + " " + nodeOrigin.tailNumber + " "
                                + nodeDest.time + " " + nodeDest.loc + " " + + nodeDest.arcNumber + " "
                                + nodeDest.tailNumber + " "  + nodeOrigin.nodeOfSameTailAfterT1
                                + " " + nodeDest.nodeOfSameTailAfterT1 + " " + nodeOrigin.nodenum + " " + nodeDest.nodenum);
                        continue;
                    }

                    if(tailNWA.equals("NDALA320041") && nodeOrigin.tailNumber.equals("NDALA320041"))
                        logger.debug("Creating connection " + nodeOrigin.time
                                + " " + nodeOrigin.loc + " " + nodeOrigin.arcNumber + " " + nodeOrigin.nodeOfSameTailAfterT1
                                + nodeDest.nodeOfSameTailAfterT1 + " " + nodeDest.time + " " + nodeDest.loc + " "
                                + nodeDest.arcNumber + " " + nodeOrigin.nodenum + " " + " " + nodeDest.nodenum);

                    if ((nodeOrigin.flagSn == 1)
                            && (nodeOrigin.time > interTime1) && !(nodeDest.tailNumber.equals(nodeOrigin.tailNumber))) {
                           formedConnectionSn = false;
                        logger.debug("DFDFDFHHHHHH " + nodeOrigin.time + " " + nodeOrigin.loc);
                        break;
                    }

                    addToGraph(g, nodeOrigin, nodeDest,"c");

                    formedConnectionSn = true;
                    int arcNumberOfNewArcCreated = createConnectionArcNew(i, j, connectionArcList); //should return new arc number, updated (5/20/2015)
                    break;
                }
            }
            if (nodeOrigin.flagSn == 1 && nodeOrigin.time > interTime1 && !formedConnectionSn) {
                for (int j = i + 1; j < nodesList.size(); j++)// check only these because topologically sorted
                {
                    Node nodeDest = nodesList.get(j);
                    if ((nodeDest.loc.equals(nodeOrigin.loc)) && nodeDest.tailNumber.equals(nodeOrigin.tailNumber)) {
                        int arcNumberOfNewArcCreated = createConnectionArcNew(i, j, connectionArcList); //should return new arc number, updated (5/20/2015)
                        formedConnectionSn = true;
                        addToGraph(g, nodeOrigin, nodeDest,"c");
                        break;
                    }
                }

            }
            if (!formedConnectionSn && nodeOrigin.flagSn == 1) {
                System.out.println("no no " + nodeOrigin.loc + nodeOrigin.flagSn + " " + nodeOrigin.tailNumber);
                throw new RuntimeException();
            }
        }

        return 1;
    }


    //special ground arcs
    public static int populateSpecialConnectionArcsNew(List<Node> nodesList,
                                                       List<TopConnectionArc> connectionArcList,
                                                       String nwaTail,
                                                       ListenableGraph<Vertex, DefaultEdge> g, int eqNum) {
        for (int i = 0; i < nodesList.size(); i++) {
            Node firstNode = nodesList.get(i);
            boolean formedCon = false;
            if (firstNode.isLastAtThisLocationBeforeT1 == true) {
                for (int j = i+1; j < nodesList.size(); j++)// check only these because topologically sorted
                {
                    Node secondNode = nodesList.get(j);
                    if (secondNode.isFirstAfterT1Unique == true) {
                        if(nwaTail.equals("NDALA320023") && firstNode.tailNumber.equals("NDALA320023"))
                            logger.info("FORMING " + nwaTail + " "
                                + firstNode.arcNumber + " " + firstNode.time + " " + firstNode.loc + " " + secondNode.loc
                                + " " + secondNode.time + " " + secondNode.tailNumber + " " +
                        firstNode.nodenum + " " + secondNode.nodenum);
                        int arcNumberOfNewArcCreated = createConnectionArcNew(i, j, connectionArcList); //should return new arc number, updated (5/20/2015)
                        formedCon = true;
                        addToGraph(g, firstNode, secondNode,"g");
                        break;
                    }
                }
                if (!formedCon && eqNum == 8) {
                    // now form the back edge as no forward edge could be made for 8
                    for (int j = 0; j < nodesList.size(); j++)// check only these because topologically sorted
                    {
                        Node secondNode = nodesList.get(j);
                        if (secondNode.isFirstAfterT1Unique == true) {
                            if (nwaTail.equals("NDALA320023") && firstNode.tailNumber.equals("NDALA320023"))
                                logger.info("FORMING " + nwaTail + " "
                                        + firstNode.arcNumber + " " + firstNode.time + " " + firstNode.loc + " " + secondNode.loc
                                        + " " + secondNode.time + " " + secondNode.tailNumber + " " +
                                        firstNode.nodenum + " " + secondNode.nodenum);
                            int arcNumberOfNewArcCreated = createConnectionArcNew(i, j, connectionArcList); //should return new arc number, updated (5/20/2015)
                            formedCon = true;
                            addToGraph(g, firstNode, secondNode, "g");
                            break;
                        }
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
    public static int createConnectionArcNew(int origin, int dest, List<TopConnectionArc> arcList) {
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
    public static List<Integer> getConnectionArcIndexFromMap(Node n, Map<Integer, List<Integer>> lookupMap){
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


    public static Map<String, SortedSet<Integer>> getCiMap(Map<String,String> configMap) {
        logger.info("Creating CIMap");
        Map<String, SortedSet<Integer>> ciMap = new HashMap<>();
        FileReader nfp = null;
        try {

            nfp = new FileReader(configMap.get("input_dir")+"A320_marla.csv"); //local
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

                String ciKey = temp[0] + temp[1] + temp[2]; //origin + destination + fleet type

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

    public static Map<String, List<Integer>> getFPMap(Map<String,String> configMap) {
        logger.info("Creating FPMap");

        //Open and read that file
        Map<String, List<Integer>> fpMap = new HashMap<>();
        //read lines
        //create keys and values
        FileReader nfp = null;
        try {

            nfp = new FileReader(configMap.get("input_dir")+"A320_marla.csv"); //local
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
        if (result == null) {//first time no entry
            arcMap.put(tailNumber, arc);
        } else if (result.dest_time < arc.dest_time) {
            arcMap.put(tailNumber, arc);
        }
    }


    public static Map<Integer, Map<Integer, Double>> getStocasticDelay(String fileName )  {
        Map<Integer, Map<Integer, Double>> scenrioDeptTimeDelayMap = new HashMap<>();
        FileReader fpScenario = null;
        try {
            fpScenario = new FileReader(fileName);
        } catch (FileNotFoundException e1) {
            // TODO Auto-generated catch block
            e1.printStackTrace();
        }

        BufferedReader brScenario = new BufferedReader(fpScenario);

        //read disruption scenario for departure time
        try {
            String lineScenario = brScenario.readLine();
            String cellHour[] = lineScenario.trim().split("\\s*,\\s*");

            lineScenario = brScenario.readLine();
            String cellMin[] = lineScenario.trim().split("\\s*,\\s*");

            int scenario_row = 0;
            while ((lineScenario = brScenario.readLine()) != null) {
                String delayValues[] = lineScenario.trim().split("\\s*,\\s*");
                Map<Integer,Double> deptTimeDelayMap = new HashMap();
                for(int col=0; col<72 ; col++){
                    int deptTimeDelayMapKey = Integer.parseInt(cellHour[col])*3600+Integer.parseInt(cellMin[col])*15*60;
                    deptTimeDelayMap.put(deptTimeDelayMapKey,  Double.parseDouble(delayValues[col]) );
                }
                scenrioDeptTimeDelayMap.put(scenario_row,deptTimeDelayMap );
                scenario_row = scenario_row+1;
            }
        } catch (IOException e) {
            logger.info("IO Exception " + e.getMessage());
        }

        return scenrioDeptTimeDelayMap;
    }


}
