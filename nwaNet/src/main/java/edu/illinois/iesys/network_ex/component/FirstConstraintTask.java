package edu.illinois.iesys.network_ex.component;


import ilog.concert.IloException;
import ilog.concert.IloLinearNumExpr;
import ilog.concert.IloNumVar;
import ilog.cplex.IloCplex;
import org.apache.log4j.Logger;

import java.util.List;
import java.util.concurrent.Callable;

import static edu.illinois.iesys.network_ex.component.NetworkUtils.getCapacity;

public class FirstConstraintTask implements Callable<String> {
    private Integer f;
    private NetworkForDisruptionForAllScenarios network;
    private int start_time;
    private IloCplex cplex;
    Logger logger;
    IloNumVar x[][];
    IloNumVar z[];

    public FirstConstraintTask(int i, NetworkForDisruptionForAllScenarios n,
                               IloCplex cplexIn, Logger logger, IloNumVar[][] xIn, IloNumVar[] zIn) {
        f = i;
        network = n;
        cplex = cplexIn;
        start_time = Integer.parseInt(network.configMap.get("start_time"));
        this.logger = logger;
        this.x = xIn;
        this.z = zIn;
    }


    public String call() {
        int numCopies = network.counterMap.get(f);
        double[] weights = new double[numCopies];
        //int[] priors = new int[numCopies];

            /*for (TopNetworkArcContainer topNetworkArcContainer: network.tailNWaMap.get(network.arcs.get(i).tailNum).getTopNetworkArcContainerList()){
                if (topNetworkArcContainer.arc1.index == i) {
                    priors[topNetworkArcContainer.copyNum] = 1;
                }
            }*/
        try {
            IloLinearNumExpr sumOfxz;
            synchronized (OptimizationAllScenario.class) {
                sumOfxz = cplex.linearNumExpr();
            }
            for (int j = 0; j < numCopies; j++) {
                weights[j] = j;
                //  priors[j] = 0;
                if ((start_time < network.arcs.get(f).origTimeOfOriginalArc)) {
                    sumOfxz.addTerm(1, x[f][j]);
                }
                if (getCapacity(network, f, j) == 0) {
                    synchronized (OptimizationAllScenario.class) {
                        cplex.addEq(x[f][j], 0); // make these x_ij zero
                    }
                }
            }
            synchronized (OptimizationAllScenario.class) {
                sumOfxz.addTerm(1, z[f]);
                cplex.addEq(sumOfxz, 1);
                cplex.addSOS1(x[f], weights);
            }
        } catch (IloException e) {
            e.printStackTrace();
        }
        return "";
    }
}

