package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import ilog.cplex.IloCplex;

import java.io.*;

public class RobustMain {

    public static void main(String[] args) {
        String fileName = "";
        int scenarioFromInput =0;
        if (args.length > 0) {
             fileName = args[0];
        }
       // if (args.length > 1) {
       //     scenarioFromInput = Integer.parseInt(args[1]);
       // }
        for (int i=1;i<15;i++) {
            int scenario = i;

            //NetworkForDisruptionReducedNWa network1 = new NetworkForDisruptionReducedNWa(scenario);
            NetworkForDisruption network1 = new NetworkForDisruption(fileName, scenario);
            network1.readTopSortedNetwork();

        // TODO Auto-generated method stub
        //System.out.println("The number of flight legs total is " + network1.number_of_flightlegs);
        // System.out.println("The number of flight legs read is "+ network1.leg_count);
        try {
            String temp = fileName.trim();
            String[] fleetType = temp.split("_"); //the first column contains string split by '_'
            edu.illinois.iesys.network_ex.component.OptimizationFromFile.solveModel2(fileName, network1,scenario,fleetType[0]);
        } catch (IloException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }

        }
    }

}
