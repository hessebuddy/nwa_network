package edu.illinois.iesys.network_ex.component;

/**
 * Created by Jane on 12/20/2015.
 */
public class TopConnectionArc {
    int arcnumber;			//used to count the number of arcs, we also need a global variable to take care of this
    int orig_top_number;	//Topologically sorted number of the origin
    int dest_top_number;	//Topologically sorted number of the destination
    Node origin;
    Node destination;

    public Node getOrigin() {
        return origin;
    }

    public void setOrigin(Node origin) {
        this.origin = origin;
    }

    public Node getDestination() {
        return destination;
    }

    public void setDestination(Node destination) {
        this.destination = destination;
    }


}
