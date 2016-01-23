package edu.illinois.iesys.network_ex.component;

/**
 * Created by Jane on 12/20/2015.
 */
public class TopConnectionArc {
    int arcnumber;			//used to count the number of arcs, we also need a global variable to take care of this
    int orig_top_number;	//Topologically sorted number of the origin
    int dest_top_number;	//Topologically sorted number of the destinationn
}
