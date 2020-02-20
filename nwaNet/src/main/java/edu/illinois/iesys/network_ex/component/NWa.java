package edu.illinois.iesys.network_ex.component;

import org.apache.log4j.*;

import java.io.*;
import java.util.*;

/**
 * Created by Jane on 12/3/2015.
 * Class representing the Time Space network for each tail number
 */
public class NWa {
    static int connectionArcNumber =0;
    static int nodeNum=0;
    static int counterForNWa=0;
    private List<TopConnectionArc> connectionArcList1;
    private HashSet<Integer> setOfFlightLegs;
    private static Logger logger = Logger.getLogger(NWa.class);
    private String tailNumber;
    private List<Node> nodeList;
    private List<TopNetworkArcContainer> topNetworkArcContainerList;


    public List<TopNetworkArcContainer> getTopNetworkArcContainerList() {
        return topNetworkArcContainerList;
    }

    public void setTopNetworkArcContainerList(List<TopNetworkArcContainer> topNetworkArcContainerList) {
        this.topNetworkArcContainerList = topNetworkArcContainerList;
    }

    public String getTailNumber() {
        return tailNumber;
    }

    public void setTailNumber(String tailNumber) {
        this.tailNumber = tailNumber;
    }

    public List<Node> getNodeList() {
        return nodeList;
    }

    public void setNodeList(List<Node> nodeList) {
        this.nodeList = nodeList;
    }


    public HashSet<Integer> getSetOfFlightLegs() {
        return setOfFlightLegs;
    }

    public void setSetOfFlightLegs(HashSet<Integer> setOfFlightLegs) {
        this.setOfFlightLegs = setOfFlightLegs;
    }

    public List<TopConnectionArc> getConnectionArcList1() {
        return connectionArcList1;
    }

    public void setConnectionArcList1(List<TopConnectionArc> connectionArcList1) {
        this.connectionArcList1 = connectionArcList1;
    }

    /**
     *
     * @param tailNumber The tail number of the flight
     * @param originalArcs list of original arcs
     *
     *  This constructor takes tail number, initial arc list, maximum shifting window and interval, CI map, Flight Plan map, Number of Copies map as arguments
     *  It contains functions to create NWa for each aircraft
     *  It will be called in Network1.java inside the loop over each tail number o tailNWa map
     */
    public NWa(String tailNumber, List<TopNetworkArc> originalArcs, Map<String, Integer> originSetMap, Map<String, SortedSet<Integer>> ciMap,
               Map<String, List<Integer>> fpMap, Map<Integer, Integer> counterMap, FileWriter fileWriterForConnectionArcs,
               List<TopNetworkArc> dnArcs, List<String> snFileLines, Map configMap, Map<String, Map<String,NavigableMap<Integer,Integer>>> nonAvailMap, String fleetType,
               Map<String, Integer> distanceMap, Map<String, NavigableMap<Integer,String>> fleetCapacityMap,
               Map<String, NavigableMap<Integer,Double>> fleetReducedCapacityMap,
               Map<Integer, Map<Integer, String>> mapOfListOfCopiesWithSameDelayAcrossNWAs,
               Map<Integer, Set<TopNetworkArc>> mapOfSetofCopiesWithSameDelay,
               Map<Integer, Map<Integer, Map<String, TopNetworkArcContainer>>> mapOfDifferentDelayCopyMap,
               String tailUsedForFindingPath, Map <Integer, Map<Integer, Integer>> mapOfDelays) {


        for(TopNetworkArc networkArc : originalArcs) {
            logger.debug("Org Arc " + tailNumber + " " + networkArc.tailNum + " " + networkArc.isOriginOfNWA + " " + networkArc.isDestinationOfNWA);
        }
        for(Map.Entry<String, SortedSet<Integer>> entry: ciMap.entrySet()) {
            logger.debug("This is CI key " + entry.getKey() + " " + entry.getValue());
        }

        for(Map.Entry<String, List<Integer>> entry: fpMap.entrySet()) {
            logger.debug("This is FP key " + entry.getKey() + " " + entry.getValue());
        }

        this.tailNumber = tailNumber;
        nodeList = new ArrayList<Node>();
        connectionArcList1 = new ArrayList<TopConnectionArc>();

        topNetworkArcContainerList = new ArrayList<TopNetworkArcContainer>(); //list of objects of topNetworkArcWrapper class

        // Here we add logic to get the earliest time the aircraft is available at each airport
        // if the aircraft is not available at any airport at time 't' we will not add the flight
        // legs that start at time less than 't' at that airport to this NWA

        // We will do this for all NWAs except the first one (i.e. tailUsedForFindingPath is null) as that NWA is used
        // for calculating all alternative paths (it is what we have in place of passenger time space network)

        int time = NetworkUtils.getStartTimeSn(tailNumber,
                snFileLines);

        String loc = NetworkUtils.getStartLocSn(tailNumber,
                snFileLines);

        Map<String, Integer> mapOfLocationTime = new HashMap<>();

        if (loc != null) {
            mapOfLocationTime.put(loc, time);
        }
        boolean added = true;
        while (tailUsedForFindingPath != null && added) {
            added = false;
            for (TopNetworkArc topNetworkArc : originalArcs) {
                if (mapOfLocationTime.containsKey(topNetworkArc.orig_ASQP)) {
                    if (topNetworkArc.orig_time >= mapOfLocationTime.get(topNetworkArc.orig_ASQP)) {
                        Integer destTime = mapOfLocationTime.get(topNetworkArc.dest_ASQP);
                        if (destTime == null) {
                            mapOfLocationTime.put(topNetworkArc.dest_ASQP, topNetworkArc.dest_time);
                            added = true;
                        } else if (topNetworkArc.dest_time < destTime) {
                            // we want the earliest time
                            mapOfLocationTime.put(topNetworkArc.dest_ASQP, topNetworkArc.dest_time);
                            added = true;
                        }
                    }
                }
            }
        }

        for(TopNetworkArc topNetworkArc : originalArcs) {

            // if the aircraft is not available do not add the flight leg
            if (tailUsedForFindingPath != null &&
                    (mapOfLocationTime.get(topNetworkArc.orig_ASQP) == null
                            || topNetworkArc.orig_time < mapOfLocationTime.get(topNetworkArc.orig_ASQP))) {
                continue;
            }

            TopNetworkArcContainer topNetworkArcContainer = new TopNetworkArcContainer();
            topNetworkArcContainer.arc1 = topNetworkArc;
            topNetworkArcContainer.copyNum =0;
            topNetworkArcContainer.fleetType = fleetType;
            //We first calculate the capacity of this flight for this aircraft type..
            // if it is zero we will not consider this aircraft.
            String depAirport = topNetworkArcContainer.arc1.orig_ASQP;
            String arrAirport = topNetworkArcContainer.arc1.dest_ASQP;
            String lookupKey = depAirport+"_"+arrAirport;
            Integer distance = distanceMap.get(lookupKey);
            logger.debug(lookupKey + " " + distance + " " + fleetType);
            int capacity = 0;
            NavigableMap<Integer, String> capMap = fleetCapacityMap.get(fleetType);
            if (capMap != null) {
                Map.Entry<Integer, String> entry = capMap.ceilingEntry(distance);
                if (entry != null) {
                    String value = entry.getValue();
                    float slope = Float.parseFloat(value.split(";")[0]);
                    float intercept = Float.parseFloat(value.split(";")[1]);
                    capacity = (int) Math.round((intercept + distance*slope)/220);
                } else {
                    capacity = 0;
                    System.out.println("***1:PRINTING FOR FLEETS NOT GIVEN 0 CAP"+" "+capacity+" "
                            + lookupKey + " " + distance + " " + fleetType + " org fleet " + topNetworkArcContainer.arc1.airType);
                }
            } else {
                capacity = 100;
                //System.out.println("***2:CAPACITY100 - PRINTING FOR FLEETS NOT GIVEN"
                //        +" "+ capacity  + " org cap " + topNetworkArcContainer.containerOrgCapacity);
            }

            topNetworkArcContainer.containerOrgCapacity = capacity; // assign the capacity before global warming consideration

            /**** This part is done only for getting the original capacity
             * only done one first time when tail used for finding path is  null
             * we set the original capacity for all original arcs
             * */


            if (tailUsedForFindingPath == null) {
                capMap = fleetCapacityMap.get(topNetworkArc.airType);
                if (capMap != null) {
                    Map.Entry<Integer, String> entry = capMap.ceilingEntry(distance);
                    if (entry != null) {
                        String value = entry.getValue();
                        float slope = Float.parseFloat(value.split(";")[0]);
                        float intercept = Float.parseFloat(value.split(";")[1]);
                        topNetworkArc.orginalCapacity = (int) Math.round((intercept + distance * slope) / 220);
                    } else {
                        topNetworkArc.orginalCapacity = 0;
                        throw new RuntimeException();
                    }
                } else {
                    topNetworkArc.orginalCapacity = 100;
                }
                System.out.println(" Org capacity " + topNetworkArc.orginalCapacity);
            }
            /**** end of getting original capacity */

            //Now we add the special logic for the PHX airport
            // We will not add any flights to this aircraft's NWA if this aircraft is not available
            //Now check if the capacity is zero

            Integer departureTime = topNetworkArcContainer.arc1.orig_time;
            Map<String, NavigableMap<Integer, Integer>> internal1 = nonAvailMap.get(fleetType);
            if (internal1 != null) {
                NavigableMap interal2 = internal1.get(depAirport);
                if (interal2 != null) {
                    Map.Entry<Integer, Integer> entry = interal2.floorEntry(departureTime);
                    if (entry != null) {
                        if (departureTime <= entry.getValue()) {
                            //capacity = capacity/2;
                            String key = fleetType + "-" + depAirport + "-" + entry.getKey();
                            NavigableMap map = fleetReducedCapacityMap.get(key);
                            if (map == null) {
                                System.out.println(key );
                            }
                            Map.Entry<Integer, Double> capEntry
                                    = map.ceilingEntry(topNetworkArcContainer.arc1.distance);
                            if (capEntry == null) {
                                capEntry = map.floorEntry(topNetworkArcContainer.arc1.distance);
                                System.out.println("Getting null " + key + " " + topNetworkArcContainer.arc1.distance);
                            }
                            logger.debug(key + " Old " + capacity + " new " + (int)Math.round((capacity * capEntry.getValue())));
                            if (configMap.get("model").equals("full")) {
                                double drop = capEntry.getValue();
                                if (capEntry.getValue() < Double.parseDouble((String)configMap.get("drop_threshold"))) {
                                    System.out.println(drop);
                                    drop = 0.0;
                                }
                                capacity = (int) Math.round((capacity * drop));
                            }
                            logger.debug("The capacity is " + capacity + " " + tailNumber);
                        }
                    }
                }
            }

            if (capacity > 0 || tailUsedForFindingPath == null) {
                topNetworkArcContainer.capacity = capacity;
                topNetworkArcContainerList.add(topNetworkArcContainer);
            } else {
                logger.debug(" Not adding Index " + topNetworkArcContainer.arc1.index + " " + tailNumber);
            }
        }

        //counting the number of copies for each original arc and put it in the counterMap value field
        for(TopNetworkArcContainer arcContainer : topNetworkArcContainerList) {
            int copyNumberSofar = counterMap.get(arcContainer.arc1.index);
            arcContainer.copyNum = copyNumberSofar;

            //Add the delay to the delay list
            Map<Integer, Integer> delayMap = mapOfDelays.get(arcContainer.arc1.index);
            if (delayMap == null){
                delayMap = new HashMap<>();
                mapOfDelays.put(arcContainer.arc1.index, delayMap);
            }
            delayMap.put(copyNumberSofar, arcContainer.arc1.delay);

            if (arcContainer.arc1.arrDelay == arcContainer.arc1.delay) {
                Map<Integer, Map <String, TopNetworkArcContainer>> mapOfOriginalCopyMap =
                        mapOfDifferentDelayCopyMap.get(arcContainer.arc1.delay);
                if (mapOfOriginalCopyMap == null) {
                    mapOfOriginalCopyMap = new HashMap<>();
                    mapOfDifferentDelayCopyMap.put(arcContainer.arc1.delay, mapOfOriginalCopyMap);
                }
                Map <String, TopNetworkArcContainer> originalCopyMap = mapOfOriginalCopyMap.get(arcContainer.arc1.index);
                if (originalCopyMap == null){
                    originalCopyMap = new HashMap<>();
                }
                originalCopyMap.put(tailNumber, arcContainer);
                mapOfOriginalCopyMap.put(arcContainer.arc1.index, originalCopyMap);
            }

            counterMap.put(arcContainer.arc1.index, copyNumberSofar +1);
            Map<Integer, String> mapOfTails =  mapOfListOfCopiesWithSameDelayAcrossNWAs.get(arcContainer.arc1.arcnumber);
            if (mapOfTails == null) {
                mapOfTails = new HashMap<>();
            }
            mapOfTails.put(copyNumberSofar, tailNumber);
            mapOfListOfCopiesWithSameDelayAcrossNWAs.put(arcContainer.arc1.arcnumber, mapOfTails);

            //Now add to the set of copies

            Set<TopNetworkArc> setOfCopies =  mapOfSetofCopiesWithSameDelay.get(arcContainer.arc1.index);
            if (setOfCopies == null) {
                setOfCopies = new HashSet<>();
            }
            setOfCopies.add(arcContainer.arc1);
            mapOfSetofCopiesWithSameDelay.put(arcContainer.arc1.index, setOfCopies);
        }

        //populate nodes
        NetworkUtils.populateNodes(nodeList, topNetworkArcContainerList);


        //populateSn
        Set<String> tailSnSet = NetworkUtils.populateNodesOrg(nodeList, tailNumber,
                snFileLines, originSetMap, configMap, nonAvailMap);

        //populateDn
        NetworkUtils.populateNodesDest(nodeList, dnArcs, tailNumber, tailSnSet);

        //sort node numbers (top numbers)
        Collections.sort(nodeList);
        //'count' variable is the rank of the listofTime after sorting
        int count=0;
        for(Node node : nodeList){
            node.nodenum = count;
            ++count;
            nodeNum++;
        }
        for(Node n : nodeList) {
            logger.debug("This is the flagSn value " + n.flagSn + " tail Number of NWA" + tailNumber + " " + n.tailNumber + " is Sn neighbor " + n.isSnNeighbor
                    + " Dn neighbor" + n.isDnNeighbor + " " + n.nodenum + " time " + n.time + " total size " + nodeList.size());
        }

        //populate connection arcs between nodes at a location
        //NetworkUtils.populateConnectionArcs(nodeList, connectionArcList);
        NetworkUtils.populateConnectionArcsNew(nodeList, connectionArcList1);

        for(TopConnectionArc carc : connectionArcList1) {
            carc.arcnumber = connectionArcNumber;
            connectionArcNumber++;
        }

        BufferedWriter bw1 = null;

        bw1 = new BufferedWriter(fileWriterForConnectionArcs);


        try {
            for (TopConnectionArc carc : connectionArcList1) {
                bw1.write(counterForNWa+","+tailNumber + "," + carc.arcnumber + "," + carc.orig_top_number + "," + carc.dest_top_number);
                bw1.write("\n");
            }
            bw1.flush();
        }catch (IOException e) {
            e.printStackTrace();
        }
        logger.debug("The number of connection arcs created for NWA " + tailNumber + " is " + connectionArcList1.size() + " for nodes " + nodeList.size());
        if (connectionArcList1.size() > 0){
            counterForNWa=counterForNWa+1;
        }
        connectionArcList1 = null;
    }


}
