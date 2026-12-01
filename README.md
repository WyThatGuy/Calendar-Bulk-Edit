# Bulk Calendar Edit

## A Java Program to Edit Multiple iCalendar Events By Seleced Criteria

### The Problem

Editing multiple events in apps like Google Calendar can be a hassle and there arent any easy-to-use solutions.

## How it Works

*stuff goes here*

## Tech Stack
* Java
* iCal4j library for easily handling iCalendar files and events in Java.

## Setup and Use Instructions

 1. Download [bulkcalendaredit-1.0.0.jar](https://github.com/WyThatGuy/Calendar-Bulk-Edit/blob/main/bulkcalendaredit/target/bulkcalendaredit-1.0.0.jar)
 2. Run `java -jar bulkcalendaredit-1.0.0.jar <path-to-ics-file>`
 3. Use help, filter, edit, preview, and reset commands to navigate and edit the calendar
 4. Export the calendar using `export <file-to-export-as>` optionally using the "filtered" argument to export just the events currently selected (i.e. `export <file-to-export-as> filtered`)
 5. Use `exit` to end the program

## Completed Features

- [x] Read File
- [x] Build Calendar from file using iCal4j
- [x] Create filters (multiple steps here)
- [x] Editing selected events
- [x] Exporting

## Demo

[Link to demo](https://www.youtube.com/watch?v=T-uFd4Ohdk0)
