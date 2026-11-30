package com.bce2;

import net.fortuna.ical4j.data.CalendarBuilder;
import net.fortuna.ical4j.model.Calendar;

import java.io.FileInputStream;

/**
 * Hello world!
 *
 */
public class App 
{
    public static void main( String[] args )
    {
        if (args.length == 0) {
            // Print usage instructions if no arguments are provided
            IO.println("Usage: java -jar bulkcalendaredit.jar <path_to_ics_file>");
            return;
        }
        Calendar calendar = null; // Initialize a Calendar object to null
        try {
            FileInputStream fin = new FileInputStream(args[0]); // Load file
            CalendarBuilder builder = new CalendarBuilder(); // Create a calendar builder
            calendar = builder.build(fin); // Build the calendar from the input stream
            // System.out.println(calendar); // Print the calendar object to the console
        } catch (Exception e) {
            IO.println("Could not build calendar: " + e.getMessage()); // Print any exceptions that occur
            return;
        }
        // Filters: date range, time range, 
        
    }
}
