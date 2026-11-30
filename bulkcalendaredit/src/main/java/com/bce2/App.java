package com.bce2;

import net.fortuna.ical4j.data.CalendarBuilder;
import net.fortuna.ical4j.data.CalendarOutputter;
import net.fortuna.ical4j.data.ParserException;

import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.component.VTimeZone;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.Component;
import net.fortuna.ical4j.model.Property;
import net.fortuna.ical4j.model.TextList;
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
import net.fortuna.ical4j.model.property.Url;
import net.fortuna.ical4j.model.property.Version;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.time.temporal.TemporalAmount;
import java.time.ZonedDateTime;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.fortuna.ical4j.model.TextList;
import net.fortuna.ical4j.model.property.Url;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.time.temporal.TemporalAmount;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
                DtStart<ZonedDateTime> dtStart = event.getDateTimeStart();
                if (dtStart == null) {
                    return false;
                }

                // Convert to LocalDate
                ZonedDateTime eventDay = dtStart.getDate();
                int comp = eventDay.toLocalDate().compareTo(target);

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

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm");
    private static final Pattern AMOUNT_PATTERN = Pattern.compile("(?:(\\d{1,6})d)?(?:(\\d{1,6})h)?(?:(\\d{1,6})m)?");
    private static final Pattern DATE_AMOUNT_PATTERN = Pattern.compile("(\\d{1,6})([dwmy])");

    private static Edit[] editList = {
        new Edit() {
            public String getName() {
                return "delete";
            }

            public EditResult applyEdit(VEvent event, String editString) throws CommandException {
                // Nothing to check, anything after the edit name is ignored
                return EditResult.DELETED;
            }

            public String getUsage() {
                return "removes every event in the current list from the calendar. Anything typed after it is ignored.\nExample: delete";
            }
        },

        new Edit() {
            public String getName() {
                return "time";
            }

            public EditResult applyEdit(VEvent event, String editString) throws CommandException {
                // Check for valid input string
                if (editString == null || editString.trim().length() < 2) {
                    throw new CommandException("Edit must look like '+1h30m' or '=14:30'");
                }

                // Check operator
                String edit = editString.trim();
                char op = edit.charAt(0);
                if (op != '+' && op != '-' && op != '=') {
                    throw new CommandException("Operator must be +, -, or =. Got '" + op + "'");
                }

                // Parse amount or time (before touching any event, so a bad edit changes nothing)
                String value = edit.substring(1).trim();
                LocalTime time = null;
                Duration amount = null;
                if (op == '=') {
                    try {
                        time = LocalTime.parse(value, TIME_FORMAT);
                    } catch (DateTimeParseException e) {
                        throw new CommandException("Time must be H:mm (24 hour). Got \"" + value + "\"");
                    }
                } else {
                    amount = parseAmount(value);
                }

                // Get event start date, skipping all-day events since they have no time
                DtStart<?> dtStart = event.getDateTimeStart();
                if (dtStart == null || dtStart.getDate() instanceof LocalDate) {
                    return EditResult.SKIPPED;
                }

                // Work out how far the event has to move
                Duration shift;
                if (op == '=') {
                    Temporal start = dtStart.getDate();
                    shift = Duration.between(start, setTimeOfDay(start, time));
                } else {
                    shift = (op == '+') ? amount : amount.negated();
                }

                // Move start and end together so the length of the event stays the same
                transformDates(event, t -> t.plus(shift));
                return EditResult.EDITED;
            }

            public String getUsage() {
                return "use + and - to move the time forward or back by an amount (d = days, h = hours, m = minutes), or = to set the start time (24 hour). The end moves with the start.\nExample: +1h30m moves events 1 hour 30 minutes later, =14:30 starts events at 2:30 PM";
            }
        },

        new Edit() {
            public String getName() {
                return "date";
            }

            public EditResult applyEdit(VEvent event, String editString) throws CommandException {
                // Check for valid input string
                if (editString == null || editString.trim().length() < 2) {
                    throw new CommandException("Edit must look like '+3d' or '=2026-12-15'");
                }

                // Check operator
                String edit = editString.trim();
                char op = edit.charAt(0);
                if (op != '+' && op != '-' && op != '=') {
                    throw new CommandException("Operator must be +, -, or =. Got '" + op + "'");
                }

                // Parse amount or date (before touching any event, so a bad edit changes nothing)
                String value = edit.substring(1).trim().toLowerCase();
                LocalDate target = null;
                long count = 0;
                char unit = 'd';
                if (op == '=') {
                    try {
                        target = LocalDate.parse(value);
                    } catch (DateTimeParseException e) {
                        throw new CommandException("Date must be yyyy-MM-dd. Got \"" + value + "\"");
                    }
                } else {
                    Matcher matcher = DATE_AMOUNT_PATTERN.matcher(value);
                    if (!matcher.matches()) {
                        throw new CommandException("Amount must look like 3d, 2w, 1m, or 1y. Got \"" + value + "\"");
                    }
                    count = Long.parseLong(matcher.group(1)) * (op == '-' ? -1 : 1);
                    unit = matcher.group(2).charAt(0);
                }

                // Get event start date
                DtStart<?> dtStart = event.getDateTimeStart();
                if (dtStart == null) {
                    return EditResult.SKIPPED;
                }

                // Work out the new start day
                LocalDate startDay = toLocalDate(dtStart.getDate());
                LocalDate newDay;
                if (op == '=') {
                    newDay = target;
                } else {
                    newDay = switch (unit) {
                        case 'w' -> startDay.plusWeeks(count);
                        case 'm' -> startDay.plusMonths(count);
                        case 'y' -> startDay.plusYears(count);
                        default -> startDay.plusDays(count);
                    };
                }

                // Move start and end by the same number of days so the length of the event stays the same
                long days = ChronoUnit.DAYS.between(startDay, newDay);
                transformDates(event, t -> t.plus(days, ChronoUnit.DAYS));
                return EditResult.EDITED;
            }

            public String getUsage() {
                return "use + and - to move the date forward or back by an amount (d = days, w = weeks, m = months, y = years), or = to set the start date. The end moves with the start.\nExample: +2w moves events two weeks later, =2026-12-15 moves events to December 15th, 2026";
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

        // Load all events into an arraylist
        ArrayList<VEvent> events = new ArrayList<>(calendar.<VEvent>getComponents(Component.VEVENT));
        IO.println("Loaded " + events.size() + " events.");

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
                if (input.trim().split("\\s+", 3).length == 1 || input.trim().split("\\s+", 3)[1].equals("")) {
                    // User doesnt provide filter -> give them list of options
                    IO.println("Filter List:");
                    for (Filter f : filterList) {
                        IO.println(f.getName() + ":\n" + f.getUsage());
                    }
                } else {
                    Filter selected = null;
                    for (Filter f : filterList) {
                        if (f.getName().equals(input.trim().split("\\s+", 3)[1])) {
                            selected = f;
                            break;
                        }
                    }

                    if (selected == null) {
                        IO.println("Command Format Error: Could Not Find Filter \"" + input.trim().split("\\s+", 3)[1] + "\"");
                        continue;
                    } else if (input.trim().split("\\s+", 3).length < 3) {
                        IO.println("Command Format Error: No criteria provided for filter");
                    } else {
                        ArrayList<VEvent> matches = new ArrayList<VEvent>();
                        try {
                            for (VEvent event : events) {
                                if (selected.eventMatchesFilter(event, input.trim().split("\\s+", 3)[2])) {
                                    matches.add(event);
                                }
                            }
                        } catch (CommandException e) {
                            IO.println("Command Format Error: Filter Error: " + e.getMessage());
                            continue;
                        }

                        // update list
                        int before = events.size();
                        events.clear();
                        events.addAll(matches);
                        IO.println("Filtered out " + (before - events.size()) + " events, " + events.size() + " remain");
                    }
                }
            } else if (input.toLowerCase().startsWith("preview")) {
                String[] parts = input.trim().split("\\s+");

                // Default to 5 events if no number is given
                int count = 5;
                if (parts.length > 1) {
                    try {
                        count = Integer.parseInt(parts[1]);
                    } catch (NumberFormatException e) {
                        IO.println("Command Format Error: Preview count must be a whole number. Got \"" + parts[1] + "\"");
                        continue;
                    }
                    if (count < 1) {
                        IO.println("Command Format Error: Preview count must be at least 1. Got " + count);
                        continue;
                    }
                }

                if (events.isEmpty()) {
                    IO.println("No events in the current list");
                    continue;
                }

                // Show the first n events in the current list
                int shown = Math.min(count, events.size());
                for (int i = 0; i < shown; i++) {
                    IO.println((i + 1) + ". " + describeEvent(events.get(i)));
                }
                IO.println("Showing " + shown + " of " + events.size() + " events");
            } else if (input.toLowerCase().startsWith("edit")) {
                // Split into: "edit", edit name, and everything after (kept as-is, since it may contain spaces)
                String[] parts = input.trim().split("\\s+", 3);

                if (parts.length == 1 || parts[1].equals("")) {
                    // User doesnt provide edit -> give them list of options
                    IO.println("Edit List:");
                    for (Edit e : editList) {
                        IO.println(e.getName() + ":\n" + e.getUsage());
                    }
                } else {
                    Edit selected = null;
                    for (Edit e : editList) {
                        if (e.getName().equalsIgnoreCase(parts[1])) {
                            selected = e;
                            break;
                        }
                    }

                    if (selected == null) {
                        IO.println("Command Format Error: Could Not Find Edit \"" + parts[1] + "\"");
                        continue;
                    }

                    // Apply the edit to every event, keeping track of what happened to each
                    String editString = parts.length < 3 ? "" : parts[2];
                    ArrayList<VEvent> remaining = new ArrayList<>();
                    ArrayList<VEvent> deleted = new ArrayList<>();
                    int edited = 0;
                    int skipped = 0;
                    try {
                        for (VEvent event : events) {
                            switch (selected.applyEdit(event, editString)) {
                                case EDITED -> {
                                    edited++;
                                    remaining.add(event);
                                }
                                case SKIPPED -> {
                                    skipped++;
                                    remaining.add(event);
                                }
                                case DELETED -> deleted.add(event);
                            }
                        }
                    } catch (CommandException e) {
                        IO.println("Command Format Error: Edit Error: " + e.getMessage());
                        continue;
                    }

                    // Remove deleted events from the calendar, then update list
                    for (VEvent event : deleted) {
                        calendar.remove(event);
                    }
                    events.clear();
                    events.addAll(remaining);

                    if (!deleted.isEmpty()) {
                        IO.println("Deleted " + deleted.size() + " events, " + events.size() + " remain");
                    } else {
                        IO.println("Edited " + edited + " events, skipped " + skipped + " that the edit didn't apply to");
                    }
                }
                        } else if (input.toLowerCase().startsWith("export")) {
                String[] parts = input.trim().split("\\s+");

                if (parts.length == 1) {
                    IO.println("Command Format Error: No filename provided");
                    continue;
                }

                // Add .ics if the user left it off
                String filename = parts[1];
                if (!filename.toLowerCase().endsWith(".ics")) {
                    filename += ".ics";
                }

                // Optional second word: only export the events left in the current list
                boolean filteredOnly = false;
                if (parts.length > 2) {
                    if (parts[2].equalsIgnoreCase("filtered")) {
                        filteredOnly = true;
                    } else {
                        IO.println("Command Format Error: Unknown option \"" + parts[2] + "\". Use 'filtered' or leave it off");
                        continue;
                    }
                }

                // Don't silently overwrite an existing file
                File file = new File(filename);
                if (file.exists()) {
                    String answer = IO.readln("\"" + filename + "\" already exists. Overwrite? (y/n): ");
                    if (!answer.trim().equalsIgnoreCase("y")) {
                        IO.println("Export cancelled");
                        continue;
                    }
                }

                // Pick what to write: the whole calendar, or a new one with only the current list
                Calendar toWrite = calendar;
                if (filteredOnly) {
                    toWrite = new Calendar();
                    for (Property p : calendar.getProperties()) {
                        toWrite.add(p);
                    }
                    for (VTimeZone vtz : calendar.<VTimeZone>getComponents(Component.VTIMEZONE)) {
                        toWrite.add(vtz);
                    }
                    for (VEvent event : events) {
                        toWrite.add(event);
                    }
                }

                try (FileOutputStream fout = new FileOutputStream(file)) {
                    new CalendarOutputter().output(toWrite, fout);
                    IO.println("Exported " + (filteredOnly ? events.size() + " filtered" : "all") + " events to " + filename);
                } catch (Exception e) {
                    IO.println("Could not export calendar: " + e.getMessage());
                }
            } else if (input.toLowerCase().startsWith("exit")) {
                IO.println("Exiting Program");
                break;
            } else if (input.toLowerCase().startsWith("reset")) {
                // add all events back to list
                events = new ArrayList<>(calendar.<VEvent>getComponents(Component.VEVENT));
            } else {
                IO.println("Command Format Error: Unrecognized Command");
            }
        }
    }

        private static final DateTimeFormatter PREVIEW_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm z");

    // Formats a temporal value from iCal4j for display, noting all-day and floating times.
    private static String formatTemporal(Temporal temporal) {
        if (temporal instanceof LocalDate d) {
            return d + " (all day)";
        } else if (temporal instanceof LocalDateTime dt) {
            return dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + " (floating)";
        } else if (temporal instanceof ZonedDateTime zdt) {
            return zdt.format(PREVIEW_FORMAT);
        } else if (temporal instanceof OffsetDateTime odt) {
            return odt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm xxx"));
        } else if (temporal instanceof Instant i) {
            return i.atZone(ZoneOffset.UTC).format(PREVIEW_FORMAT);
        }
        return temporal.toString();
    }

    // summarizes an event
    private static String describeEvent(VEvent event) {
        StringBuilder sumString = new StringBuilder();

        // Name (SUMMARY in iCalendar)
        Summary summary = event.getSummary();
        sumString.append("Name: ").append(summary == null || summary.getValue() == null ? "(none)" : summary.getValue());

        // Start and end (end is optional in iCalendar, may be missing)
        DtStart<?> dtStart = event.getDateTimeStart();
        DtEnd<?> dtEnd = event.getDateTimeEnd();
        sumString.append("\n    Start: ").append(dtStart == null ? "(none)" : formatTemporal(dtStart.getDate()));
        sumString.append("\n    End: ").append(dtEnd == null ? "(none)" : formatTemporal(dtEnd.getDate()));

        // An event can have multiple categories properties, each with multiple values
        List<String> categoryNames = new ArrayList<>();
        for (Categories categories : event.<Categories>getProperties(Property.CATEGORIES)) {
            categoryNames.addAll(categories.getCategories().getTexts());
        }
        sumString.append("\n    Categories: ").append(categoryNames.isEmpty() ? "(none)" : String.join(", ", categoryNames));

        // Url
        Url url = event.getUrl();
        sumString.append("\n    Url: ").append(url == null ? "(none)" : url.getValue());

        // Description (flattened to one line and cut short so long ones don't flood the screen)
        Description description = event.getDescription();
        String text = (description == null || description.getValue() == null) ? "" : description.getValue().replaceAll("\\s+", " ").trim();
        if (text.length() > 60) {
            text = text.substring(0, 57) + "...";
        }
        sumString.append("\n    Description: ").append(text.isEmpty() ? "(none)" : text);

        return sumString.toString();
    }

        /**
     * Converts a temporal value from iCal4j into a LocalDate.
     * All-day events are already a LocalDate, but timed events come back as
     * ZonedDateTime, OffsetDateTime, Instant, or LocalDateTime.
     */
    private static LocalDate toLocalDate(Temporal temporal) {
        if (temporal instanceof LocalDate d) {
            return d;
        } else if (temporal instanceof LocalDateTime dt) {
            return dt.toLocalDate();
        } else if (temporal instanceof ZonedDateTime zdt) {
            return zdt.toLocalDate();
        } else if (temporal instanceof OffsetDateTime odt) {
            return odt.toLocalDate();
        } else if (temporal instanceof Instant i) {
            return i.atZone(ZoneOffset.UTC).toLocalDate();
        }
        throw new CommandException("Unsupported date type: " + temporal.getClass().getSimpleName());
    }

    /** Parses amounts like "1h30m", "45m", or "2d" into a Duration. */
    private static Duration parseAmount(String text) {
        String value = text.trim().toLowerCase();
        Matcher matcher = AMOUNT_PATTERN.matcher(value);
        if (value.isEmpty() || !matcher.matches()) {
            throw new CommandException("Amount must look like 1h30m, 45m, or 2d. Got \"" + text.trim() + "\"");
        }
        long days = matcher.group(1) == null ? 0 : Long.parseLong(matcher.group(1));
        long hours = matcher.group(2) == null ? 0 : Long.parseLong(matcher.group(2));
        long minutes = matcher.group(3) == null ? 0 : Long.parseLong(matcher.group(3));
        return Duration.ofDays(days).plusHours(hours).plusMinutes(minutes);
    }

    /** Applies the same change to an event's start and end (if it has one). */
    private static void transformDates(VEvent event, UnaryOperator<Temporal> change) {
        DtStart<?> dtStart = event.getDateTimeStart();
        if (dtStart != null) {
            event.replace(new DtStart<>(change.apply(dtStart.getDate())));
        }
        DtEnd<?> dtEnd = event.getDateTimeEnd();
        if (dtEnd != null) {
            event.replace(new DtEnd<>(change.apply(dtEnd.getDate())));
        }
    }

    /** Sets the time of day, keeping the date and zone. UTC values are treated as being in UTC. */
    private static Temporal setTimeOfDay(Temporal temporal, LocalTime time) {
        if (temporal instanceof Instant i) {
            return i.atZone(ZoneOffset.UTC).with(time).toInstant();
        }
        return temporal.with(time);
    }

    /** Moves a timed value into a zone. Floating times get the zone attached, all-day dates are left alone. */
    private static Temporal toZone(Temporal temporal, ZoneId zone) {
        if (temporal instanceof ZonedDateTime z) {
            return z.withZoneSameInstant(zone);
        } else if (temporal instanceof OffsetDateTime o) {
            return o.atZoneSameInstant(zone);
        } else if (temporal instanceof Instant i) {
            return i.atZone(zone);
        } else if (temporal instanceof LocalDateTime l) {
            return l.atZone(zone);
        }
        return temporal;
    }

    /** Length of an event, from DTEND if it has one, otherwise from DURATION. */
    private static Duration getEventDuration(VEvent event) {
        DtStart<?> dtStart = event.getDateTimeStart();
        DtEnd<?> dtEnd = event.getDateTimeEnd();

        if (dtStart != null && dtEnd != null) {
            if (dtStart.getDate() instanceof LocalDate s && dtEnd.getDate() instanceof LocalDate e) {
                return Duration.ofDays(ChronoUnit.DAYS.between(s, e));
            }
            return Duration.between(dtStart.getDate(), dtEnd.getDate());
        }

        // iCal4j's Duration property has the same name as java.time.Duration, so it's written out in full
        for (net.fortuna.ical4j.model.property.Duration d :
                event.<net.fortuna.ical4j.model.property.Duration>getProperties(Property.DURATION)) {
            TemporalAmount amount = d.getDuration();
            if (amount instanceof Duration dur) {
                return dur;
            } else if (amount instanceof Period p) {
                return Duration.ofDays(p.getDays());
            }
        }

        // No end or duration: all-day events last one day, timed events are instantaneous
        return (dtStart != null && dtStart.getDate() instanceof LocalDate) ? Duration.ofDays(1) : Duration.ZERO;
    }

    /** Sets an event's length by writing a DTEND (and dropping any DURATION, since they can't coexist). */
    private static void setEventDuration(VEvent event, Duration duration) {
        Temporal start = event.getDateTimeStart().getDate();
        Temporal end;
        if (start instanceof LocalDate) {
            // All-day events are whole days, and last at least one
            end = start.plus(Math.max(1, duration.toDays()), ChronoUnit.DAYS);
        } else {
            end = start.plus(duration);
        }
        event.removeAll(Property.DURATION);
        event.replace(new DtEnd<>(end));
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

    protected interface Edit {
        String getName();

        // Applies the edit to the event and reports what happened to it
        EditResult applyEdit(VEvent event, String editString) throws CommandException;

        String getUsage();
    }

    protected enum EditResult {
        EDITED,     // event was changed
        SKIPPED,    // edit doesn't apply to this event (e.g. a time edit on an all-day event)
        DELETED     // event should be removed from the calendar
    }

}
