package edu.illinois.iesys.network_ex.component;

import org.junit.Assert;
import org.junit.Test;
import sun.swing.SwingUtilities2;

import java.io.*;
import java.util.*;

/**
 * Created by janel on 2/8/18.
 */
public class DFSTest  {

    @Test
    public void testRunDFS2() throws Exception {

    }


    @Test
    public void testRunDFS() throws Exception {
        Map<String, String> config = new HashMap<>();
        config = RobustMainForAllScenarios.parseFile("/Users/janel/git/nwa_network/small_example/config320small.txt");
        //config = RobustMainForAllScenarios.parseFile("/Users/janel/git/nwa_network/config320BTS.txt");
        //config = RobustMainForAllScenarios.parseFile("/Users/janel/git/nwa_network/config320Day.txt");
        config.put("start_time", "0");
        config.put("inter_time", "80000");
        config.put("inter_time_2nd", "80000");
        config.put("end_time", "80000");
        config.put("max_of_max_holdingTime", "100");
        System.out.println(config.get("input_file_dn"));
        NetworkForDisruptionForAllScenarios orgNetwork = new NetworkForDisruptionForAllScenarios(config, 0, 100, 10);
        orgNetwork.readTopSortedNetwork();

        //NWa nWa = orgNetwork.tailNWaMap.get("NDALA320002");
        //Assert.assertNotNull(nWa);
        Random random = new Random();
        Node source = new Node(); // source
        source.loc = "LAX";
        source.time = 47360;
        source.arcNumber = random.nextInt();
        source.copyNumber = random.nextInt();

        Node demand = new Node(); //demand
        demand.loc = "SAN";
        demand.time = 800000;
        demand.arcNumber = random.nextInt();
        demand.copyNumber = random.nextInt();
        List<List<int[]>> paths = DFS.runDFS(orgNetwork.tailNWaMap, source, demand);


        File foutResult = new File("/Users/janel/git/nwa_network/day_example" +File.separator
                + "out" + ".txt");
        FileOutputStream fosResult = null;
        try {
            fosResult = new FileOutputStream(foutResult);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        BufferedWriter bwResult = new BufferedWriter(new OutputStreamWriter(fosResult));


        Set<Integer> arcs = new HashSet<>();
        int maxCopy = 0;
        for (List<int[]> strings : paths) {
            for (int[] s : strings) {
                //String[] parts = s.split("-");
                arcs.add(s[0]);
                Integer copyNum = s[1];
                if(copyNum > maxCopy) {
                    maxCopy = copyNum;
                }
                bwResult.write(s[0]+'-'+s[1]);
                System.out.print( s[0]+"-"+s[1] + " ");
            }
            bwResult.write("");
            System.out.println("");
        }

        for(Integer s : arcs) {
            System.out.println(s);
        }
        System.out.println("Max copies " + maxCopy );
        bwResult.write("the length of nodeList:" + paths.size());
        System.out.println("the length of nodeList:" + paths.size());
        //Assert.assertEquals(96, postPaths.size());

    }

}