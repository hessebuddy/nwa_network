package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import ilog.cplex.IloCplex;

import java.io.*;

public class RobustMain {

    public static void main(String[] args) {
        for (int i=15;i<16;i++) {
            int scenario = i;

            //NetworkForDisruptionReducedNWa network1 = new NetworkForDisruptionReducedNWa(scenario);
            NetworkForDisruption network1 = new NetworkForDisruption(scenario);
            network1.readTopSortedNetwork();

        // TODO Auto-generated method stub
        //System.out.println("The number of flight legs total is " + network1.number_of_flightlegs);
        // System.out.println("The number of flight legs read is "+ network1.leg_count);
        try {
            edu.illinois.iesys.network_ex.component.OptimizationFromFile.solveModel2(network1,scenario);
        } catch (IloException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }

        }
    }

}
