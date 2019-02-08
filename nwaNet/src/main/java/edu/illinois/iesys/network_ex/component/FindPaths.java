package edu.illinois.iesys.network_ex.component;
import org.apache.log4j.Logger;

import java.util.*;

class Path{
    public List<Node> nodeList;
    public Integer numOfArcs;
    public List<int[]> arcList;

    public Path() {
        this.nodeList = new ArrayList<>();
        this.arcList = new ArrayList<>();
        numOfArcs = 0;
    }
}

public class FindPaths {
    private static Logger logger = Logger.getLogger(FindPaths.class);

    static int count = 0;

    public static void addPath(List<List<int[]>> pathList, Node dest) {

        Stack<Node> nodeStack = new Stack<>();
        while (dest != null) {
            nodeStack.push(dest);
            dest = dest.parent;
        }
        List<int[]> path = new ArrayList<>();
        while (nodeStack.size() > 1) {
            Node node = nodeStack.pop();
            if (node.arcNumber == nodeStack.peek().arcNumber
                    && node.copyNumber == nodeStack.peek().copyNumber) {
                //path.add(node.arcNumber +"-" + node.copyNumber);
                int[] tempPath = new int[2];
                tempPath[0] = node.arcNumber;
                tempPath[1] = node.copyNumber;
                path.add(tempPath);
            }
        }

        pathList.add(path);
    }


    public static void addPathOnlyArcs(Set<List<Integer>> pathList, Node dest) {

        Stack<Node> nodeStack = new Stack<>();
        while (dest != null) {
            nodeStack.push(dest);
            dest = dest.parent;
        }
        List<Integer> path = new ArrayList<>();
        while (nodeStack.size() > 1) {
            Node node = nodeStack.pop();
            if (node.arcNumber == nodeStack.peek().arcNumber
                    && node.copyNumber == nodeStack.peek().copyNumber) {
                //path.add(node.arcNumber +"-" + node.copyNumber);
                path.add(node.arcNumber);
            }
        }

        pathList.add(path);
    }


    /**
     * Genius implementation of finding all paths using non recursive BFS with stack.
     */
    public static void findPathsUsingQueue(Map<Node, List<Node>> graphMap, Node start, Node end, Path path,
                                           List<List<int[]>> pathList, int pathSizeLimit) {
        Queue<Node> queue = new PriorityQueue<>();
        start.parent = null;
        queue.add(start);

        while(!queue.isEmpty()) {
            // get the node from the head
            Node node = queue.poll();

            if (end.loc.equals(node.loc)) {
                addPath(pathList, node);
                if(pathList.size() > pathSizeLimit) {
                    return;
                }
                continue;
            }

            if (node.pathLength == 2) {
                continue;
            }


            // Get all adjacent vertices of the popped vertex s
            // If a adjacent has not been visited, then push it
            // to the queue.
            List<Node> nodeList = graphMap.get(node);

            if (nodeList != null) {
                for (Node v : nodeList) {
                    v.parent = node;
                    queue.add(v);
                    if (node.arcNumber == v.arcNumber
                            && node.copyNumber == v.copyNumber) {
                        v.pathLength = node.pathLength + 1;
                    } else {
                        v.pathLength = node.pathLength;
                    }
                }
            }
            //System.out.println("coming here");


        }

    }

    public static void clearNodeValues(Map<Node, List<Node>> graph1) {
        //Reset the values for nodes
        for(Map.Entry<Node, List<Node>> entry: graph1.entrySet()) {
            entry.getKey().pathLength = 0;
            entry.getKey().parent = null;
            for (Node n: entry.getValue()) {
                n.pathLength = 0;
                n.parent = null;
            }
        }
    }

    /**
     * Genius implementation of finding all paths using non recursive FindPaths with stack.
     */
    public static void findPathsUsingStack(Map<Node, List<Node>> graphMap, Node start, Node end, Path path,
                                           List<List<int[]>> pathList, int pathSizeLimit) {

        Stack<Node> stack = new Stack<>();
        start.parent = null;
        stack.push(start);

        while(!stack.empty()) {
            // Pop a vertex from stack
            Node node = stack.pop();

            if (end.loc.equals(node.loc)) {
                addPath(pathList, node);
                if(pathList.size() >= pathSizeLimit) {
                    return;
                }
                continue;
            }

            if (node.pathLength == 2) {
                continue;
            }


            // Get all adjacent vertices of the popped vertex s
            // If a adjacent has not been visited, then puah it
            // to the stack.
            List<Node> nodeList = graphMap.get(node);

            if (nodeList != null) {
                for (Node v : nodeList) {
                    v.parent = node;
                    stack.push(v);
                    if (node.arcNumber == v.arcNumber
                            && node.copyNumber == v.copyNumber) {
                        v.pathLength = node.pathLength + 1;
                    } else {
                        v.pathLength = node.pathLength;
                    }
                    //System.out.println("pushgin " + v.loc + " " + v.time + " " + stack.size());
                }
            }
            //System.out.println("coming here");


        }

    }


    /**
     * Genius implementation of finding all paths using non recursive FindPaths with stack.
     */
    public static void findPathsUsingStackWithOnlyArcs(Map<Node, List<Node>> graphMap, Node start, Node end, Path path,
                                                       Set<List<Integer>> pathList, int pathSizeLimit) {

        Stack<Node> stack = new Stack<>();
        start.parent = null;
        stack.push(start);

        while(!stack.empty()) {
            // Pop a vertex from stack
            Node node = stack.pop();

            if (end.loc.equals(node.loc)) {
                addPathOnlyArcs(pathList, node);
                if(pathList.size() >= pathSizeLimit) {
                    return;
                }
                continue;
            }

            if (node.pathLength == 2) {
                continue;
            }


            // Get all adjacent vertices of the popped vertex s
            // If a adjacent has not been visited, then push it
            // to the stack.
            List<Node> nodeList = graphMap.get(node);

            if (nodeList != null) {
                for (Node v : nodeList) {
                    v.parent = node;
                    stack.push(v);
                    if (node.arcNumber == v.arcNumber
                            && node.copyNumber == v.copyNumber) {
                        v.pathLength = node.pathLength + 1;
                    } else {
                        v.pathLength = node.pathLength;
                    }
                    //System.out.println("pushgin " + v.loc + " " + v.time + " " + stack.size());
                }
            }
            //System.out.println("coming here  " + System.nanoTime());

        }

    }

    public static Map<Node, List<Node>> createGraphFromTailMap(Map<String,
            NWa> tailNWaMap, List<Node> startNodes, List<Node> endNodes) {
        Map<Node, List<Node>> graphMap = new HashMap<>();
        //We now need to create the connection arcs
        List<Node> nodeListAll = new ArrayList<>(); //store all the nodes
        List<TopNetworkArcContainer> topNetworkArcContainerList = new ArrayList<>(); // store all the arcs from all nwa's

        nodeListAll.addAll(startNodes);
        nodeListAll.addAll(endNodes);

        //First we add all the nodes in the new list and sort it
        for(NWa nWa: tailNWaMap.values()) {
            nodeListAll.addAll(nWa.getNodeList());
            List<TopNetworkArcContainer> topNetworkArcContainerList1 = nWa.getTopNetworkArcContainerList();
            for (TopNetworkArcContainer topNetworkArcContainer: topNetworkArcContainerList1) {
                if (topNetworkArcContainer.arc1.considerForPathCalculation == true) {
                    topNetworkArcContainerList.add(topNetworkArcContainer);
                }
            }
            break; // we just take one nwa to find all the paths
        }
        //We remove all the Dn and Sn nodes first
        for (int i = 0; i < nodeListAll.size(); i++) {
            Node node = nodeListAll.get(i);
            if (node.flagSn == 1 || node.flagSn == 2) {
                nodeListAll.remove(node);
            }
        }
        Collections.sort(nodeListAll);
        List<TopConnectionArc> connectionArcList = new ArrayList<>();
        NetworkUtils.populateConnectionArcsNew(nodeListAll, connectionArcList);

        for(TopNetworkArcContainer topNetworkArcContainer:  topNetworkArcContainerList) {
            Node origin = topNetworkArcContainer.getOrigin();
            Node destination = topNetworkArcContainer.getDestination();
            List<Node> adjList = graphMap.get(origin);
            if (adjList == null) {
                List<Node> list = new ArrayList<>();
                list.add(destination);
                graphMap.put(origin, list);
            }
        }
        for(TopConnectionArc topConnectionArc:  connectionArcList) {
            Node origin = topConnectionArc.getOrigin();
            Node destination = topConnectionArc.getDestination();
            List<Node> adjList = graphMap.get(origin);
            if (adjList == null) {
                List<Node> list = new ArrayList<>();
                list.add(destination);
                graphMap.put(origin, list);
            } else {
                adjList.add(destination);
            }
        }
        return graphMap;
    }

    public static List findPaths(Map<String, NWa> tailNWaMap, Node source, Node demand, int pathSizeLimit) {

        Map<Node, List<Node>> graph1 = createGraphFromTailMap(tailNWaMap, null, null);
        //exit(0);

        Path itinerary = new Path(); //itinerary
        List<List<int[]>> itList= new ArrayList<>(); //list of itineraries
        findPathsUsingStack(graph1, source, demand, itinerary, itList, pathSizeLimit); //FindPaths DFS
        //findPathsUsingQueue(graph1, source, demand, itinerary, itList, pathSizeLimit); //BFS
        //findPaths(graph1, source, demand, itinerary, itList);
        clearNodeValues(graph1);
        return itList;
    }

    public static Set findPathsReturnsSet(Node source, Node demand,
                                          int pathSizeLimit, Map<Node, List<Node>> graph1) {
        Path itinerary = new Path(); //itinerary
        Set<List<Integer>> itList= new HashSet<>(); //list of itineraries
        findPathsUsingStackWithOnlyArcs(graph1, source, demand, itinerary, itList, pathSizeLimit); //FindPaths DFS
        //findPathsUsingQueue(graph1, source, demand, itinerary, itList, pathSizeLimit); //BFS
        //findPaths(graph1, source, demand, itinerary, itList);
        clearNodeValues(graph1);
        return itList;
    }

}