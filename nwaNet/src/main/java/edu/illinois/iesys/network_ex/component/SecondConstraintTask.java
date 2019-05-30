package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import ilog.concert.IloLinearNumExpr;
import ilog.concert.IloNumVar;
import ilog.cplex.IloCplex;
import org.apache.log4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import static edu.illinois.iesys.network_ex.component.OptimizationAllScenario.nodeToIncomingArc;
import static edu.illinois.iesys.network_ex.component.OptimizationAllScenario.nodeToOutgoingArc;

public class SecondConstraintTask implements Callable<String> {
    private String tailNum;
    private NetworkForDisruptionForAllScenarios network;
    private int start_time;
    private int inter_time;
    private List<TopConnectionArc> connectionArcList;
    private IloCplex cplex;
    Logger logger;
    IloNumVar x[][];
    IloNumVar y[];

    public SecondConstraintTask(String tailNum, List<TopConnectionArc> conList,
                                NetworkForDisruptionForAllScenarios n,
                                IloCplex cplexIn, Logger logger, IloNumVar[][] xIn, IloNumVar[] yIn) {
        this.tailNum = tailNum;
        network = n;
        start_time = Integer.parseInt(network.configMap.get("start_time"));
        inter_time = Integer.parseInt(network.configMap.get("inter_time"));
        connectionArcList = conList;
        cplex = cplexIn;
        this.logger = logger;
        this.x = xIn;
        this.y = yIn;
    }

    public String call() throws IloException {
        NWa nwa = network.tailNWaMap.get(tailNum);
        List<Node> nodesList;
        nodesList    = nwa.getNodeList();
        Map nodeToIncomingArcMap = nodeToIncomingArc(connectionArcList);
        Map nodeToOutgoingArcMap = nodeToOutgoingArc(connectionArcList);
        Integer count = 0;
        for (Node node : nodesList) { //and going through for each node
            IloLinearNumExpr sumOfyx = null;
            synchronized (OptimizationAllScenario.class) {
                sumOfyx = cplex.linearNumExpr();
            }
            List<Integer> index1 = NetworkUtils.getConnectionArcIndexFromMap(node, nodeToOutgoingArcMap); // ground arc which this node is origin
            List<Integer> index2 = NetworkUtils.getConnectionArcIndexFromMap(node, nodeToIncomingArcMap); // node is destination
            logger.trace(" index1 " + index1.size() + " index2 " + index2.size() + " node flag " + node.flagSn
                    + " arc num " + node.arcNumber + " flight tail " + node.nodenum + " loc " + node.loc);
            //if node is tail then add it to the rhs
            //if node is head then add it to lhs
            int index3 = node.arcNumber;
            int index4 = node.copyNumber;

            //if start node, only outgoing arcs - move all rhs into lhs except s^n
            if (node.flagSn == 1) {
                for (int index : index1) { //outgoing
                    logger.trace("y[" + index + "] is connection arc sn");
                    sumOfyx.addTerm(-1, y[index]);
                }
                //cplex.addEq(sumOfyx, -1); //comment this and added next two
                // We add a new bool variable array
                synchronized (OptimizationAllScenario.class) {
                    sumOfyx.addTerm(1, cplex.boolVar());
                    cplex.addEq(sumOfyx, 0);
                    count++;
                }
            } else if (node.flagSn == 2) {
                for (int index : index2) {
                    logger.trace("y[" + index + "] is connection arc dn");
                    sumOfyx.addTerm(1, y[index]);
                }
                //cplex.addEq(sumOfyx, 1); //comment this and added next two
                // We add a new bool variable array
                synchronized (OptimizationAllScenario.class) {
                    sumOfyx.addTerm(-1, cplex.boolVar());
                    cplex.addEq(sumOfyx, 0);
                    count++;
                }
            } else if (node.flagSn == 3) {
                logger.trace("Node number is " + node.nodenum);
                if (node.flight_tail == 1) {

                    if((start_time< network.arcs.get(index3).origTimeOfOriginalArc) &&
                            (network.arcs.get(index3).origTimeOfOriginalArc<=inter_time)){
                        logger.trace("1.if: x[" + index3 + "][" + index4 + "]["+0+"]added to the outgoing org time " +
                                network.arcs.get(index3).origTimeOfOriginalArc);
                        sumOfyx.addTerm(-1, x[index3][index4]);

                    }else if(inter_time <network.arcs.get(index3).origTimeOfOriginalArc ) {
                        logger.trace("2.elseif: x[" + index3 + "][" + index4 + "]"+"added to the outgoing time "
                                + network.arcs.get(index3).origTimeOfOriginalArc);
                        sumOfyx.addTerm(-1, x[index3][index4]);
                    }
                } else {
                    if((start_time < network.arcs.get(index3).origTimeOfOriginalArc) &&
                            (network.arcs.get(index3).origTimeOfOriginalArc<=inter_time)){
                        logger.trace("3.if: x[" + index3 + "][" + index4 + "]"+"added to the incoming");
                        sumOfyx.addTerm(1, x[index3][index4]);

                    }else if(inter_time<network.arcs.get(index3).origTimeOfOriginalArc) {
                        logger.trace("4.elseif: x[" + index3 + "][" + index4 + "]"+"added to the incoming");
                        sumOfyx.addTerm(1, x[index3][index4]);
                    }
                }
                for (int index : index1) { //outgoing
                    logger.trace("y[" + index + "] is outgoing connection arc");
                    sumOfyx.addTerm(-1, y[index]);
                }
                for (int index : index2) {
                    logger.trace("y[" + index + "] is incoming connection arc");
                    sumOfyx.addTerm(1, y[index]);
                }
                synchronized (OptimizationAllScenario.class) {
                    sumOfyx.addTerm(-1, cplex.boolVar()); // we add a new bool variable
                    cplex.addEq(sumOfyx, 0);
                    count++;
                }
            }
        }
        nwa.setNodeList(null); //making node list null
        nwa.setSetOfFlightLegs(null); // make flight legs null

        return count.toString();
    }
}
