package edu.illinois.iesys.network_ex.component;

/**
 * Created by Jane on 12/19/2015.
 */
public class TopNetworkArcContainer {
    TopNetworkArc arc1;
    int copyNum;
    int capacity = 0;
    int containerOrgCapacity = 0; // the original capacity before global warming
    Node origin;
    Node destination;
    String fleetType;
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
