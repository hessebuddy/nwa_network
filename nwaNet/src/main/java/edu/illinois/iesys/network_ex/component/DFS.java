package edu.illinois.iesys.network_ex.component;
import java.util.*;

class Path{
    public List<Node> nodeList;
    public Integer numOfArcs;
    public List<String> arcList;

    public Path() {
        this.nodeList = new ArrayList<>();
        this.arcList = new ArrayList<>();
        numOfArcs = 0;
    }
}

public class DFS {


    public static Map<Node, List<Node>> createGraphFromTailMap(Map<String, NWa> tailNWaMap, Node source, Node demand){
        Map<Node, List<Node>> graphMap = new HashMap<>();
        //We now need to create the connection arcs
        List<Node> nodeListAll = new ArrayList<>(); //store all the nodes
        List<TopNetworkArcContainer> topNetworkArcContainerList = new ArrayList<>(); // store all the arcs from all nwa's

        nodeListAll.add(source);
        nodeListAll.add(demand);

        //First we add all the nodes in the new list and sort it
        for(NWa nWa: tailNWaMap.values()) {
            nodeListAll.addAll(nWa.getNodeList());
            topNetworkArcContainerList.addAll(nWa.getTopNetworkArcContainerList());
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

    public static List runDFS(Map<String, NWa> tailNWaMap, Node source, Node demand) {

        Map<Node, List<Node>> graph1 = createGraphFromTailMap(tailNWaMap, source, demand);
        //exit(0);

        Path itinerary = new Path(); //itinerary
        List<List<String>> itList= new ArrayList<>(); //list of itineraries
        findPaths(graph1, source, demand, itinerary, itList);

        return itList;
     }


    public static void findPaths(Map<Node, List<Node>> graphMap, Node start, Node end, Path path,
    List<List<String>> pathList) {

        if (path.nodeList.isEmpty()) {
            path.nodeList.add(start);

        }

        if (start.loc.equals(end.loc)) {
            List<String> tempList = new ArrayList<>();
            tempList.addAll(path.arcList);
            pathList.add(tempList);
            return;
        }
        // If we already have two arcs we dont go any further
        if (path.numOfArcs == 2) {
            return;
        }
        if (null != graphMap.get(start)) {
            for (Node nextNode : graphMap.get(start)) {
                String arc = null;
                if (path.nodeList.get(path.nodeList.size() - 1).arcNumber == nextNode.arcNumber
                        && path.nodeList.get(path.nodeList.size() - 1).copyNumber == nextNode.copyNumber) {
                    path.numOfArcs++;
                    arc = nextNode.arcNumber + "-" + nextNode.copyNumber; // Create the arc object to add
                    path.arcList.add(arc);
                }
                path.nodeList.add(nextNode);
                System.out.println(path.nodeList.size());
                findPaths(graphMap, nextNode, end, path, pathList);

                path.nodeList.remove(nextNode);
                if (path.nodeList.get(path.nodeList.size() - 1).arcNumber == nextNode.arcNumber
                        && path.nodeList.get(path.nodeList.size() - 1).copyNumber == nextNode.copyNumber) {
                    path.numOfArcs--;
                    path.arcList.remove(arc); // we remove the same object that was added. SAME OBJECT is important
                }
            }
        } else {
            System.out.println(start.loc);
            System.out.println(start.tailNumber + " " + start.arcNumber);
            System.out.println(start.time);
        }
    }


    public static void findPathsUsingStack(Map<Node, List<Node>> graphMap, Node start, Node end, Path path,
                                 List<List<String>> pathList) {

        Stack<Node> stack = new Stack<>();
        stack.push(start);

        do {
            Node cur = stack.peek();
            if (path.nodeList.isEmpty()) {
                path.nodeList.add(cur);

            }
            if (cur.loc.equals(end.loc)) {
                List<String> tempList = new ArrayList<>();
                tempList.addAll(path.arcList);
                pathList.add(tempList);
                return;
            }
            // If we already have two arcs we dont go any further
            if(path.numOfArcs == 2) {
                return;
            }
            if (graphMap.get(cur) == null) {
                String arc = null;
                if(path.nodeList.get(path.nodeList.size() -1).arcNumber == cur.arcNumber
                        && path.nodeList.get(path.nodeList.size() -1).copyNumber == cur.copyNumber) {
                    path.numOfArcs++;
                    arc = cur.arcNumber + "-" + cur.copyNumber; // Create the arc object to add
                    path.arcList.add(arc);
                }
                path.nodeList.add(cur);
                stack.pop();
                System.out.println("popping " + cur.loc);
            } else {
                for (Node child :graphMap.get(start)) {
                    stack.push(child);
                    System.out.println("pushing " + child.loc);
                }
            }
        }
        while (!stack.isEmpty());

    }
}
