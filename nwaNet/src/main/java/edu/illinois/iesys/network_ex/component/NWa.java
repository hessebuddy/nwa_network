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
    //private List<TopNetworkArc> connectionArcList;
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


   /* public List<TopNetworkArc> getConnectionArcList() {
        return connectionArcList;
    }*/
    public List<TopConnectionArc> getConnectionArcList1() {
        return connectionArcList1;
    }

    /*public void setConnectionArcList(List<TopNetworkArc> connectionArcList) {
        this.connectionArcList = connectionArcList;
    }*/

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
    public NWa(String tailNumber, List<TopNetworkArc> originalArcs, int maxWindow, int interval, Map<String, SortedSet<Integer>> ciMap,
               Map<String, List<Integer>> fpMap, Map<Integer, Integer> counterMap, FileWriter fileWriterForConnectionArcs, String FD, Map<String,String> configMap) {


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
        //connectionArcList = new ArrayList<TopNetworkArc>();
        connectionArcList1 = new ArrayList<TopConnectionArc>();

        topNetworkArcContainerList = new ArrayList<TopNetworkArcContainer>(); //list of objects of topNetworkArcWrapper class


        for(TopNetworkArc topNetworkArc : originalArcs) {
            TopNetworkArcContainer topNetworkArcContainer = new TopNetworkArcContainer();
            topNetworkArcContainer.arc1 = topNetworkArc;
            topNetworkArcContainer.copyNum =0;
            topNetworkArcContainerList.add(topNetworkArcContainer);
        }


        //counting the number of copies for each original arc and put it in the counterMap value field
        for(TopNetworkArcContainer arcContainer : topNetworkArcContainerList) {
            int copyNumberSofar = counterMap.get(arcContainer.arc1.index);
            arcContainer.copyNum = copyNumberSofar;
            counterMap.put(arcContainer.arc1.index, copyNumberSofar +1);
        }

        //populate nodes
        NetworkUtils.populateNodes(nodeList, topNetworkArcContainerList, tailNumber);


        //populateSn
        NetworkUtils.populateNodesOrgDest(nodeList, "sn", configMap.get("input_file_sn")+configMap.get("time_period")+".txt", tailNumber, configMap.get("input_dir"), configMap);

        //populateDn
        NetworkUtils.populateNodesOrgDest(nodeList, "dn", configMap.get("input_file_dn"), tailNumber, configMap.get("input_dir"), configMap);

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
        /*for(TopNetworkArc carc : connectionArcList) {
            carc.arcnumber = connectionArcNumber;
            reverseConnLookup.put(carc.arcnumber, carc);
            connectionArcNumber++;
        }*/

        for(TopConnectionArc carc : connectionArcList1) {
            carc.arcnumber = connectionArcNumber;
            //reverseConnLookup.put(carc.arcnumber, carc);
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
