package edu.illinois.iesys.network_ex.component;

import java.util.Comparator;

public class Node implements Comparator<Node>, Comparable<Node>{

    int nodenum;         //The number of the node in the topological sort
    int time;           //The time of the node
    String loc;          //The location of the node
    int flight_tail;      //is 1 if it is the tail of a flight node
    int arcNumber; // arcs that this node belongs to - added for cplex coding 5/20, 2015 this is the index of arc
    int copyNumber; // copy of arc that this node belongs to - added for cplex coding 5/20, 2015
    int arcN; //arcnumber in the arc, different from index (it is the k of arc i.e. x_i^ka)
    String aircraftTypeNode; //aircraft type - added to incorporate aircraft info
    String tailNumber; //tail number of each flight leg
    int flagSn; // if supply node 1, demand node 2, intermediate node 3
    boolean isSnNeighbor = false;
    boolean isDnNeighbor = false;
    Node parent; // The parent node
    int pathLength; // The path length
    boolean isOnlyForFindingPathEnd = false;
    boolean isOnlyForFindingPathStart = false;
    boolean considerNode = true;

    public Node(){
    }

    /**
     * Compares this object with the specified object for order.  Returns a
     * negative integer, zero, or a positive integer as this object is less
     * than, equal to, or greater than the specified object.
     * <p>
     * <p>The implementor must ensure <tt>sgn(x.compareTo(y)) ==
     * -sgn(y.compareTo(x))</tt> for all <tt>x</tt> and <tt>y</tt>.  (This
     * implies that <tt>x.compareTo(y)</tt> must throw an exception iff
     * <tt>y.compareTo(x)</tt> throws an exception.)
     * <p>
     * <p>The implementor must also ensure that the relation is transitive:
     * <tt>(x.compareTo(y)&gt;0 &amp;&amp; y.compareTo(z)&gt;0)</tt> implies
     * <tt>x.compareTo(z)&gt;0</tt>.
     * <p>
     * <p>Finally, the implementor must ensure that <tt>x.compareTo(y)==0</tt>
     * implies that <tt>sgn(x.compareTo(z)) == sgn(y.compareTo(z))</tt>, for
     * all <tt>z</tt>.
     * <p>
     * <p>It is strongly recommended, but <i>not</i> strictly required that
     * <tt>(x.compareTo(y)==0) == (x.equals(y))</tt>.  Generally speaking, any
     * class that implements the <tt>Comparable</tt> interface and violates
     * this condition should clearly indicate this fact.  The recommended
     * language is "Note: this class has a natural ordering that is
     * inconsistent with equals."
     * <p>
     * <p>In the foregoing description, the notation
     * <tt>sgn(</tt><i>expression</i><tt>)</tt> designates the mathematical
     * <i>signum</i> function, which is defined to return one of <tt>-1</tt>,
     * <tt>0</tt>, or <tt>1</tt> according to whether the value of
     * <i>expression</i> is negative, zero or positive.
     *
     * @param o the object to be compared.
     * @return a negative integer, zero, or a positive integer as this object
     * is less than, equal to, or greater than the specified object.
     * @throws NullPointerException if the specified object is null
     * @throws ClassCastException   if the specified object's type prevents it
     *                              from being compared to this object.
     */
    public int compareTo(Node o) {
        if (this == o) return 0;
        if (this.time == o.time) {
            if (this.isOnlyForFindingPathStart) {
                return -1;
            } else if (o.isOnlyForFindingPathStart) {
                return 1;
            } else if (this.isOnlyForFindingPathEnd) {
                return 1;
            } else if (o.isOnlyForFindingPathEnd) {
                return -1;
            }

            if (this.flagSn ==1 || (this.flight_tail == 0 && o.flight_tail ==1)) {
                return -1;
            }
            if (o.flagSn == 1 || (o.flight_tail == 0 && this.flight_tail == 1)) {
                return 1;
            }
            return this.nodenum - o.nodenum;
        }
        return this.time - o.time;
    }

    /**
     * Compares its two arguments for order.  Returns a negative integer,
     * zero, or a positive integer as the first argument is less than, equal
     * to, or greater than the second.<p>
     * <p>
     * In the foregoing description, the notation
     * <tt>sgn(</tt><i>expression</i><tt>)</tt> designates the mathematical
     * <i>signum</i> function, which is defined to return one of <tt>-1</tt>,
     * <tt>0</tt>, or <tt>1</tt> according to whether the value of
     * <i>expression</i> is negative, zero or positive.<p>
     * <p>
     * The implementor must ensure that <tt>sgn(compare(x, y)) ==
     * -sgn(compare(y, x))</tt> for all <tt>x</tt> and <tt>y</tt>.  (This
     * implies that <tt>compare(x, y)</tt> must throw an exception if and only
     * if <tt>compare(y, x)</tt> throws an exception.)<p>
     * <p>
     * The implementor must also ensure that the relation is transitive:
     * <tt>((compare(x, y)&gt;0) &amp;&amp; (compare(y, z)&gt;0))</tt> implies
     * <tt>compare(x, z)&gt;0</tt>.<p>
     * <p>
     * Finally, the implementor must ensure that <tt>compare(x, y)==0</tt>
     * implies that <tt>sgn(compare(x, z))==sgn(compare(y, z))</tt> for all
     * <tt>z</tt>.<p>
     * <p>
     * It is generally the case, but <i>not</i> strictly required that
     * <tt>(compare(x, y)==0) == (x.equals(y))</tt>.  Generally speaking,
     * any comparator that violates this condition should clearly indicate
     * this fact.  The recommended language is "Note: this comparator
     * imposes orderings that are inconsistent with equals."
     *
     * @param o1 the first object to be compared.
     * @param o2 the second object to be compared.
     * @return a negative integer, zero, or a positive integer as the
     * first argument is less than, equal to, or greater than the
     * second.
     * @throws NullPointerException if an argument is null and this
     *                              comparator does not permit null arguments
     * @throws ClassCastException   if the arguments' types prevent them from
     *                              being compared by this comparator.
     */
    public int compare(Node o1, Node o2) {
        if (o1 == o2) return 0;
        if (o1.time == o2.time) {
            if (o1.isOnlyForFindingPathStart) {
                return -1;
            } else if (o2.isOnlyForFindingPathStart) {
                return 1;
            } else if (o1.isOnlyForFindingPathEnd) {
                return 1;
            } else if (o2.isOnlyForFindingPathEnd) {
                return -1;
            }
            if (o1.flagSn ==1 || o1.flight_tail == 0) {
                return -1;
            }
            if (o2.flagSn == 1 || o2.flight_tail == 0) {
                return 1;
            }
        }
        return o1.time - o2.time;
    }
}
