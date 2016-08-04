package edu.illinois.iesys.network_ex.component;

public class TopNetworkFlightLeg {


    int FlightLinkID;		//the numbering of flight links 1..num_f_leg, this is used in generating the constraint matrix as the row index
    int f_num;				//flight number assigned by CO
    int org_num;			//origin city node #, topologically sorted
    String org;			//origin city airport code
    int des_num;			//destination city node #, topologically sorted
    String des;			//destination city airport code
    int dept_t;				//departure time in min
    int arrv_t;				//arrival time + MTT, in min
    int day;				//which day does the *origin* of this flight leg belong to?

    //int orig_citytimepairID; // use AddLegInfo() to get this information
    //int dest_citytimepairID;
    //int flight_leg;			//flight_leg = 1 if it is a flight leg, flight_leg=0 if it is a ground arc
    //float showavg;			//the number of passengers on this flight network (leg? ~L) based on passenger flow data
    //int blockminutes;		//the number of minutes for this flight, which has to take into consideration of time zones.
    int distance;
    String aircraft; //type of aircraft - added to incorporate aircraft info
    String tail_num; //tail number of each flight leg

    int isOriginOfTimeNet;//will be one if this arc is originating  for that fight tail number, otherwise 0
    int isDestinationOfTImeNet; // will be one if this arc is destinating for the flight tail number, otherwise 0
    double flightTime; //minutes
    double delay1;


}
