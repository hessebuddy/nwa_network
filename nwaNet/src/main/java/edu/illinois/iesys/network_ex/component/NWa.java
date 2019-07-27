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

    public Map<Integer, List<TopNetworkArcContainer>> getTopNetworkArcContainerMap() {
        return topNetworkArcContainerMap;
    }

    private Map<Integer, List<TopNetworkArcContainer>> topNetworkArcContainerMap;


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
     * @param originSetMap
     * @param ciMap
     * @param fpMap
     * @param counterMap
     * @param fileWriterForConnectionArcs
     * @param dnArcs
     * @param snFileLines
     * @param configMap
     *
     *  This constructor takes tail number, initial arc list, maximum shifting window and interval, CI map, Flight Plan map, Number of Copies map as arguments
     *  It contains functions to create NWa for each aircraft
     *  It will be called in Network1.java inside the loop over each tail number o tailNWa map
     */
    public NWa(String tailNumber, List<TopNetworkArc> originalArcs, Map<String, Integer> originSetMap, Map<String, SortedSet<Integer>> ciMap,
               Map<String, List<Integer>> fpMap, Map<Integer, Integer> counterMap, FileWriter fileWriterForConnectionArcs,
               List<TopNetworkArc> dnArcs, List<String> snFileLines,
               Map configMap, int equationNumber,
               Integer interTime1, Map<Integer, List<TopNetworkArcContainer>> topNetworkArcContainerMap) {

        this.topNetworkArcContainerMap = topNetworkArcContainerMap;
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


        for(TopNetworkArc topNetworkArc : originalArcs) {
            if (equationNumber == 6 || (equationNumber > 6
                    && topNetworkArc.origTimeOfOriginalArc <= interTime1)
                    || (equationNumber > 6 && tailNumber.equals(topNetworkArc.tailNum))) {
                TopNetworkArcContainer topNetworkArcContainer = new TopNetworkArcContainer();
                topNetworkArcContainer.arc1 = topNetworkArc;
                topNetworkArcContainer.copyNum = 0;
                topNetworkArcContainerList.add(topNetworkArcContainer);
            }
        }

        Map<String, Integer> lastArcsBeforeT1 = new HashMap<>(); //Map of all the last arcs at all locations before T1
        Map<String, Integer> firstArcsAfterT1 = new HashMap<>(); // All first arcs after T1 at all locations
        Map<String, Integer> firstArcsAfterT1Time = new HashMap<>(); // Map of times used for calculation only
        Map<String, Integer> lastArcsBeforeT1Time = new HashMap<>(); // Map of times used for calculation only
        Integer firstArcAfterT1 = 0, firstArcAfterT1Time = 0; // the first arc of this tail after T1 and time

        //counting the number of copies for each original arc and put it in the counterMap value field
        for(TopNetworkArcContainer arcContainer : topNetworkArcContainerList) {
            int copyNumberSofar = counterMap.get(arcContainer.arc1.originalArcNumber);
            arcContainer.copyNum = copyNumberSofar;

            if (arcContainer.arc1.origTimeOfOriginalArc <= interTime1 && equationNumber > 6) {
                String key = arcContainer.arc1.tailNum + "," + arcContainer.arc1.orig_ASQP + "org";
                if (lastArcsBeforeT1.get(key) == null) {
                    lastArcsBeforeT1.put(key,
                            1000000 * arcContainer.arc1.originalArcNumber + arcContainer.copyNum);
                    lastArcsBeforeT1Time.put(key, arcContainer.arc1.orig_time);
                } else if (lastArcsBeforeT1Time.get(key) <= arcContainer.arc1.orig_time) {
                    lastArcsBeforeT1.put(key,
                            1000000 * arcContainer.arc1.originalArcNumber + arcContainer.copyNum);
                    lastArcsBeforeT1Time.put(key, arcContainer.arc1.orig_time);
                    //System.out.println("Adding " + key + " " + (1000000*arcContainer.arc1.originalArcNumber + arcContainer.copyNum));
                }
            }

            if (arcContainer.arc1.origTimeOfOriginalArc > interTime1 && equationNumber > 6) {
                String key = arcContainer.arc1.tailNum + "," + arcContainer.arc1.orig_ASQP + "org";
                if (firstArcsAfterT1.get(key) == null) {
                    firstArcsAfterT1.put(key,
                            1000000 * arcContainer.arc1.originalArcNumber + arcContainer.copyNum);
                    firstArcsAfterT1Time.put(key, arcContainer.arc1.orig_time);
                } else if (arcContainer.arc1.orig_time < firstArcsAfterT1Time.get(key)) {
                    firstArcsAfterT1.put(key,
                            1000000 * arcContainer.arc1.originalArcNumber + arcContainer.copyNum);
                    firstArcsAfterT1Time.put(key, arcContainer.arc1.orig_time);
                    //System.out.println("Adding " + key + " " + (1000000*arcContainer.arc1.originalArcNumber + arcContainer.copyNum));
                }
            }


            if (arcContainer.arc1.origTimeOfOriginalArc > interTime1 && equationNumber > 6) {
                if (firstArcAfterT1 == 0) {
                    firstArcAfterT1 =
                            1000000 * arcContainer.arc1.originalArcNumber + arcContainer.copyNum;
                    firstArcAfterT1Time = arcContainer.arc1.orig_time;
                } else if (arcContainer.arc1.orig_time < firstArcAfterT1Time) {
                    firstArcAfterT1 =
                            1000000 * arcContainer.arc1.originalArcNumber + arcContainer.copyNum;
                    firstArcAfterT1Time = arcContainer.arc1.orig_time;
                }
            }

            counterMap.put(arcContainer.arc1.originalArcNumber, copyNumberSofar +1);
            if (equationNumber > 6) {
                List listOfCopies = topNetworkArcContainerMap.get(arcContainer.arc1.originalArcNumber);
                if (listOfCopies == null) {
                    topNetworkArcContainerMap.put(arcContainer.arc1.originalArcNumber, new ArrayList<TopNetworkArcContainer>());
                }
                topNetworkArcContainerMap.get(arcContainer.arc1.originalArcNumber).add(arcContainer);
            }
        }


        //populate nodes
        NetworkUtils.populateNodes(nodeList, topNetworkArcContainerList,
                lastArcsBeforeT1, firstArcsAfterT1, firstArcAfterT1);


        //populateSn
        Set<String> tailSnSet = NetworkUtils.populateNodesOrg(nodeList, tailNumber, snFileLines, originSetMap, configMap);

        //populateDn
        // Only used for 6
        if (equationNumber == 6) {
            NetworkUtils.populateNodesDest(nodeList, dnArcs, tailNumber, tailSnSet);
        }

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
        if (equationNumber > 6) {
            NetworkUtils.populateConnectionArcsNewFor78(nodeList, connectionArcList1);
            NetworkUtils.populateSpecialConnectionArcsNew(nodeList, connectionArcList1);
        } else {
            NetworkUtils.populateConnectionArcsNewFor6(nodeList, connectionArcList1);
        }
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
        connectionArcList1 = null;
        counterForNWa=counterForNWa+1;
    }


}
