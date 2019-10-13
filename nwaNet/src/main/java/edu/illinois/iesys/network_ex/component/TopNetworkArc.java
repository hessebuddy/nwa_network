package edu.illinois.iesys.network_ex.component;

public class TopNetworkArc   {
    int arcnumber;       //used to count the number of arcs, we also need a global variable to take care of this
    int originalArcNumber; // Keeps track of the original flight leg number remains same in all copies of arc
    int flight_num;
    int orig_top_number;   //Topologically sorted number of the origin
    int dest_top_number;   //Topologically sorted number of the destinationn
    String orig_ASQP;        //ASQP code of the origin
    String dest_ASQP;        //ASQP code of the destination
    int day;
    int orig_time;          //original departure time + actual delay
    int dest_time;
    int flight_arc;          //0/1 variable indicating if it is a flight arc
    int count;          //number of times arcs crosses the count line
    int distance;   //travel distance in mile
    int numberOfCopies; // keep track of number of copies created
    String airType; //Type of aircraft - added to incorporate aircraft info
    String tailNum; //tail number of each flight leg
    int CI;
    int fuelBurn;
    int isOriginOfNWA;//will be one if this arc is originating  for that fight tail number, otherwise 0
    int isDestinationOfNWA; // will be one if this arc is destinating for the flight tail number, otherwise 0
    int delay;
    int arrDelay; //arrival delay
    int haulType;
    int index; //consectutive numbers from real count of arcs in the list
    int origTimeOfOriginalArc;
    int destTimeofOriginalArc;
    boolean isOriginal;
    int orginalCapacity; // the original capacity as calculated from the initial state
}
