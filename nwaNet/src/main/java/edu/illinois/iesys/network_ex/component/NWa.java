package edu.illinois.iesys.network_ex.component;

import org.apache.log4j.*;

import java.io.*;
import java.util.*;
import org.jgrapht.*;
import org.jgrapht.graph.*;

import javax.swing.*;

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

    public void showGraph (ListenableGraph<Vertex, DefaultEdge> g, String nwa) {
        JGraphDemo applet = new JGraphDemo(g);
        applet.init();

        JFrame frame = new JFrame();
        frame.getContentPane().add(applet);
        frame.setTitle("NWA of " + nwa);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.pack();
        frame.setVisible(true);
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
                if (topNetworkArc.origTimeOfOriginalArc > interTime1 && equationNumber > 6) {
                    topNetworkArcContainer.isSpecificToThisNWAAfterT1 = true;
                }
            }
        }

        Map<String, Integer> lastArcBeforeT1AtEachLocTime = new HashMap<>(); // Map of times used for calculation only
        Integer firstArcAfterT1Time = 0; // the first arc of this tail after T1 and time
        Integer firstArcAfterT1Number = -1; // the first arc of this tail after T1
        Map<String, Integer> lastArcBeforeT1ForAllTail = new HashMap<>(); // Map of times used for calculation only
        Map<String, Integer> lastArcBeforeT1ForAllTailTime = new HashMap<>(); // Map of times used for calculation only


        //counting the number of copies for each original arc and put it in the counterMap value field
        for(TopNetworkArcContainer arcContainer : topNetworkArcContainerList) {
            int copyNumberSofar = counterMap.get(arcContainer.arc1.index);
            arcContainer.copyNum = copyNumberSofar;

            if (arcContainer.arc1.origTimeOfOriginalArc <= interTime1 && equationNumber > 6) {
                String key = arcContainer.arc1.orig_ASQP;
                /*if (lastArcBeforeT1AtEachLocTime.get(key) == null) {
                    lastArcBeforeT1AtEachLocTime.put(key, arcContainer.arc1.orig_time);
                } else if (arcContainer.arc1.orig_time > lastArcBeforeT1AtEachLocTime.get(key)) {
                    lastArcBeforeT1AtEachLocTime.put(key, arcContainer.arc1.orig_time);
                    //System.out.println("Adding " + key + " " + (1000000*arcContainer.arc1.originalArcNumber + arcContainer.copyNum));
                }

                key = arcContainer.arc1.dest_ASQP;

                if (lastArcBeforeT1AtEachLocTime.get(key) == null) {
                    lastArcBeforeT1AtEachLocTime.put(key, arcContainer.arc1.dest_time);
                } else if (arcContainer.arc1.dest_time > lastArcBeforeT1AtEachLocTime.get(key)) {
                    lastArcBeforeT1AtEachLocTime.put(key, arcContainer.arc1.dest_time);
                    //System.out.println("Adding " + key + " " + (1000000*arcContainer.arc1.originalArcNumber + arcContainer.copyNum));
                }*/

                key = arcContainer.arc1.dest_ASQP + "-" + arcContainer.arc1.tailNum;

                if (lastArcBeforeT1ForAllTail.get(key) == null) {
                    lastArcBeforeT1ForAllTail.put(key, arcContainer.arc1.index);
                    lastArcBeforeT1ForAllTailTime.put(key, arcContainer.arc1.origTimeOfOriginalArc);
                    //System.out.println("Adding " + key + " " + (1000000*arcContainer.arc1.originalArcNumber + arcContainer.copyNum));
                } else if (arcContainer.arc1.origTimeOfOriginalArc > lastArcBeforeT1ForAllTailTime.get(key)) {
                    lastArcBeforeT1ForAllTail.put(key, arcContainer.arc1.index);
                    lastArcBeforeT1ForAllTailTime.put(key, arcContainer.arc1.origTimeOfOriginalArc);
                    //System.out.println("Adding " + key + " " + (1000000*arcContainer.arc1.originalArcNumber + arcContainer.copyNum));
                }


                key = arcContainer.arc1.orig_ASQP + "-" + arcContainer.arc1.tailNum;

                if (lastArcBeforeT1ForAllTail.get(key) == null) {
                    lastArcBeforeT1ForAllTail.put(key, arcContainer.arc1.index);
                    lastArcBeforeT1ForAllTailTime.put(key, arcContainer.arc1.origTimeOfOriginalArc);
                } else if (arcContainer.arc1.origTimeOfOriginalArc > lastArcBeforeT1ForAllTailTime.get(key)) {
                    lastArcBeforeT1ForAllTail.put(key, arcContainer.arc1.index);
                    lastArcBeforeT1ForAllTailTime.put(key, arcContainer.arc1.origTimeOfOriginalArc);
                    //System.out.println("Adding " + key + " " + (1000000*arcContainer.arc1.originalArcNumber + arcContainer.copyNum));
                }

            }


            if (arcContainer.arc1.origTimeOfOriginalArc > interTime1 && equationNumber > 6) {
                if (firstArcAfterT1Time == 0) {
                    firstArcAfterT1Time = arcContainer.arc1.origTimeOfOriginalArc;
                    firstArcAfterT1Number = arcContainer.arc1.index;
                } else if (arcContainer.arc1.origTimeOfOriginalArc < firstArcAfterT1Time) {
                    firstArcAfterT1Time = arcContainer.arc1.origTimeOfOriginalArc;
                    firstArcAfterT1Number = arcContainer.arc1.origTimeOfOriginalArc;
                }
            }

            counterMap.put(arcContainer.arc1.index, copyNumberSofar +1);
            if (equationNumber > 6) {
                List listOfCopies = topNetworkArcContainerMap.get(arcContainer.arc1.index);
                if (listOfCopies == null) {
                    topNetworkArcContainerMap.put(arcContainer.arc1.index, new ArrayList<TopNetworkArcContainer>());
                }
                topNetworkArcContainerMap.get(arcContainer.arc1.index).add(arcContainer);
            }
        }

        // create a JGraphT graph
        ListenableGraph<Vertex, DefaultEdge> g =
                new DefaultListenableGraph<>(new DefaultDirectedGraph<>(DefaultEdge.class));

        //populate nodes
        NetworkUtils.populateNodes(nodeList, topNetworkArcContainerList,
                firstArcAfterT1Number, tailNumber, lastArcBeforeT1ForAllTail, g, interTime1);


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

        if (equationNumber > 6) {
            NetworkUtils.populateConnectionArcsNewFor78(nodeList, connectionArcList1, interTime1, tailNumber,g);
            NetworkUtils.populateSpecialConnectionArcsNew(nodeList, connectionArcList1, tailNumber,g, equationNumber);
        } else {
            NetworkUtils.populateConnectionArcsNewFor6(nodeList, connectionArcList1, g);
        }

        for(TopConnectionArc carc : connectionArcList1) {
            carc.arcnumber = connectionArcNumber;
            connectionArcNumber++;
        }

        if (this.tailNumber.equals("NDALA320041") && equationNumber == 8) {
            //showGraph(g, tailNumber);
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
