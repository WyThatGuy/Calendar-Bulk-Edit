package com.bce2;

import net.fortuna.ical4j.data.CalendarBuilder;
import net.fortuna.ical4j.data.CalendarOutputter;
import net.fortuna.ical4j.data.ParserException;

import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.Property;
import net.fortuna.ical4j.model.property.CalScale;
import net.fortuna.ical4j.model.property.Categories;
import net.fortuna.ical4j.model.property.Description;
import net.fortuna.ical4j.model.property.DtEnd;
import net.fortuna.ical4j.model.property.DtStamp;
import net.fortuna.ical4j.model.property.DtStart;
import net.fortuna.ical4j.model.property.Location;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.RRule;
import net.fortuna.ical4j.model.property.Status;
import net.fortuna.ical4j.model.property.Summary;
import net.fortuna.ical4j.model.property.Uid;
import net.fortuna.ical4j.model.property.Version;

import java.io.FileInputStream;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import java.util.Date;

/**
 * Hello world!
 *
 */
public class App 
{
    private static Filter[] filterList = {
        new Filter() {
            public String getName() {
                return "startDate";
            }

            public boolean eventMatchesFilter(VEvent event, String filterString) throws CommandException {
                // Check for valid input string
                if (filterString == null || filterString.trim().length() < 2) {
                    throw new CommandException("Filter must look like '>2026-12-15");
                }

                // Check operator
                String filter = filterString.trim();
                char op = filter.charAt(0);
                if (op != '<' && op != '>' && op != '=') {
                    throw new CommandException("Operator must be <, >, or =. Got '" + op + "'");
                }

                // Parse date
                LocalDate target;
                try {
                    target = LocalDate.parse(filter.substring(1).trim());
                } catch (DateTimeParseException e) {
                    throw new CommandException("Date must be yyyy-MM-dd. Got \"" + filter.substring(1).trim() + "\"");
                }

                // Get event start date
                DtStart<LocalDate> dtStart = event.getDateTimeStart();
                if (dtStart == null) {
                    return false;
                }

                // Convert to LocalDate
                LocalDate eventDay = dtStart.getDate();
                int comp = eventDay.compareTo(target);

                // Switch op
                return switch (op) {
                    case '<' -> comp < 0;
                    case '>' -> comp > 0;
                    default -> comp == 0;
                };
            }

            public String getUsage() {
                return "use >, <, and = to specify if the startDate is > (after), < (before), or = (exactly equal to) what comes after it.\nExample: >2026-12-15 means after December 12th, 2026";
            }
        },

        new Filter() {
            public String getName() {
                return "endDate";
            }

            public boolean eventMatchesFilter(VEvent event, String filterString) throws CommandException {
                // Check for valid input string
                if (filterString == null || filterString.trim().length() < 2) {
                    throw new CommandException("Filter must look like '>2026-12-15");
                }

                // Check operator
                String filter = filterString.trim();
                char op = filter.charAt(0);
                if (op != '<' && op != '>' && op != '=') {
                    throw new CommandException("Operator must be <, >, or =. Got '" + op + "'");
                }

                // Parse date
                LocalDate target;
                try {
                    target = LocalDate.parse(filter.substring(1).trim());
                } catch (DateTimeParseException e) {
                    throw new CommandException("Date must be yyyy-MM-dd. Got \"" + filter.substring(1).trim() + "\"");
                }

                // Get event end date
                DtEnd<LocalDate> dtEnd = event.getDateTimeEnd();
                if (dtEnd == null) {
                    return false;
                }

                // Convert to LocalDate
                LocalDate eventDay = dtEnd.getDate();
                int comp = eventDay.compareTo(target);

                // Switch op
                return switch (op) {
                    case '<' -> comp < 0;
                    case '>' -> comp > 0;
                    default -> comp == 0;
                };
            }

            public String getUsage() {
                return "use >, <, and = to specify if the endDate is > (after), < (before), or = (exactly equal to) what comes after it.\nExample: >2026-12-15 means after December 12th, 2026";
            }
        },

        new Filter() {
            public String getName() {
                return "name";
            }

            public boolean eventMatchesFilter(VEvent event, String filterString) throws CommandException {
                // Check for valid input string
                if (filterString == null || filterString.trim().isEmpty()) {
                    throw new CommandException("Filter must contain text to search for, like 'meeting'");
                }
                String search = filterString.trim().toLowerCase();

                // Get event name (SUMMARY in iCalendar)
                Summary summary = event.getSummary();
                if (summary == null || summary.getValue() == null) {
                    return false;
                }

                // Case-insensitive "contains" match
                return summary.getValue().toLowerCase().contains(search);
            }

            public String getUsage() {
                return "matches events whose name contains the given text (not case sensitive).\nExample: team meeting matches \"Weekly Team Meeting\"";
            }
        },

        new Filter() {
            public String getName() {
                return "category";
            }

            public boolean eventMatchesFilter(VEvent event, String filterString) throws CommandException {
                // Check for valid input string
                if (filterString == null || filterString.trim().isEmpty()) {
                    throw new CommandException("Filter must contain a category name, like 'work'");
                }
                String search = filterString.trim();

                // An event can have multiple CATEGORIES properties, each with multiple values
                for (Categories categories : event.<Categories>getProperties(Property.CATEGORIES)) {
                    for (String category : categories.getCategories().getTexts()) {
                        // Case-insensitive exact match
                        if (category.trim().equalsIgnoreCase(search)) {
                            return true;
                        }
                    }
                }
                return false;
            }

            public String getUsage() {
                return "matches events that have a category exactly equal to the given text (not case sensitive).\nExample: work matches events categorized as \"Work\" but not \"Homework\"";
            }
        },

        new Filter() {
            public String getName() {
                return "description";
            }

            public boolean eventMatchesFilter(VEvent event, String filterString) throws CommandException {
                // Check for valid input string
                if (filterString == null || filterString.trim().isEmpty()) {
                    throw new CommandException("Filter must contain text to search for, like 'agenda'");
                }
                String search = filterString.trim().toLowerCase();

                // Get event description
                Description description = event.getDescription();
                if (description == null || description.getValue() == null) {
                    return false;
                }

                // Case-insensitive "contains" match
                return description.getValue().toLowerCase().contains(search);
            }

            public String getUsage() {
                return "matches events whose description contains the given text (not case sensitive).\nExample: agenda matches any description containing \"Agenda\"";
            }
        }
    };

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
        // main user interaction loop:
        while (true) {
            String input = IO.readln("Enter command (type 'help' for options): "); // Prompt user for input
            if (input.equalsIgnoreCase("exit")) {
                break;
            } else if (input.toLowerCase().startsWith("help")) {
                IO.println("Commands:");
                IO.println("filter <data> <criteria> - update list to only events that match filter");
                IO.println("preview <n> - show first n events in current list");
                IO.println("edit <data> <change> - update all events in list with given change");
                IO.println("export <filename> - export file with name filename");
                IO.println("exit - end program");
            } else if (input.toLowerCase().startsWith("filter")) {
                if (input.split(" ").length == 1 || input.split(" ")[1].equals("")) {
                    // User doesnt provide filter -> give them list of options
                    IO.println("Filter List:");
                    for (Filter f : filterList) {
                        IO.println(f.getName() + ":\n" + f.getUsage());
                    }
                }
            } else if (input.toLowerCase().startsWith("preview")) {

            } else if (input.toLowerCase().startsWith("edit")) {

            } else if (input.toLowerCase().startsWith("export")) {

            } else if (input.toLowerCase().startsWith("exit")) {
                IO.println("Exiting Program");
                break;
            } else {
                IO.println("Command Format Error: Unrecognized Command");
            }
        }
    }

    protected interface Filter {
        String getName();

        boolean eventMatchesFilter(VEvent event, String filterString) throws CommandException;

        String getUsage();
    }

    static class CommandException extends RuntimeException {
        protected CommandException() {
            super();
        }

        protected CommandException(String message) {
            super(message);
        }
    }

}
