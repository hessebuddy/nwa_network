package edu.illinois.iesys.network_ex.component;

import java.util.Comparator;

public class TopElement implements Comparator<TopElement> , Comparable<TopElement>{
    Integer time;
    Integer arcIndex;

    public TopElement(Integer t, Integer idx) {
        time = t;
        arcIndex = idx;
    }


    public int compare(TopElement t1, TopElement t2){
        return t1.time - t2.time;
    }

    public int compareTo(TopElement t1) {
        return this.time - t1.time;
    }


}
