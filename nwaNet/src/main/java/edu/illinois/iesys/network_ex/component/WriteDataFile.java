package edu.illinois.iesys.network_ex.component;

        import java.io.FileNotFoundException;
        import java.io.FileReader;
        import java.io.FileWriter;
        import java.io.Writer;

public class WriteDataFile {
    int number_of_flightlegs;//the number of flight legs in the 3-day network
    int number_of_strings;
    int[] count;
    int p;


    public WriteDataFile(int number_of_flightlegs, int number_of_strings){
        this.number_of_flightlegs = number_of_flightlegs;
        p = number_of_flightlegs/4;
        count = new int [p*number_of_strings];

    }




}
