package edu.illinois.iesys.network_ex.component;

import ilog.concert.IloException;
import org.junit.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

public class RobustMainForAllScenariosTest {

    @Test
    public void runModel() throws IOException, IloException{
        Map<String, String> m1 = RobustMainForAllScenarios.parseFile("src/test/resources/config320Small.txt");
        m1.put("start_time", "0");
        m1.put("end_time", "98100");
        m1.put("inter_time", "28500");
        RobustMainForAllScenarios.runModel(m1, Integer.parseInt(m1.get("max_holdingTime")), Integer.parseInt(m1.get("holding_interval")));
    }
}