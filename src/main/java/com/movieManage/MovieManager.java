package com.movieManage;

import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MovieManager {
    private final String movieFilePath;
    private final String imageUploadDir;

    public MovieManager(String movieFilePath, String imageUploadDir) {
        this.movieFilePath = movieFilePath;
        this.imageUploadDir = imageUploadDir;
    }

    /**
     * Read all movies from the storage file
     */
    public List<Movie> getAllMovies() {
        List<Movie> movies = new ArrayList<>();
        File file = new File(movieFilePath);

        if (!file.exists()) return movies;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;

            while ((line = br.readLine()) != null) {
                try {
                    String[] parts = line.split(",", -1); // allow empty fields
                    if (parts.length >= 4) {
                        String title = parts[0];
                        String director = parts.length > 1 ? parts[1] : "";
                        String mainCharacter = parts.length > 2 ? parts[2] : "";
                        String image = "movie-images/" + parts[3]; // prepend image folder
                        
                        // Initialize with reasonable defaults
                        String[] showingDates = new String[0];
                        String[] timeSlots = new String[0];
                        String[] screens = new String[0];
                        double pricePremium = 0.0;
                        double priceBoutique = 0.0;
                        double priceStandard = 0.0;
                        
                        // Safely extract data based on the file format
                        // For older entries, some values might be in different positions
                        // We need special handling to avoid parsing time as prices
                        
                        // First, identify where the screens and prices are by looking for 
                        // "Premium", "Boutique", "Standard" keywords
                        List<Integer> screenPositions = new ArrayList<>();
                        for (int i = 4; i < parts.length; i++) {
                            if (parts[i].equals("Premium") || parts[i].equals("Boutique") || parts[i].equals("Standard")) {
                                screenPositions.add(i);
                            }
                        }
                        
                        // If we found screen positions, we can determine the data structure
                        if (!screenPositions.isEmpty()) {
                            // Everything before the first screen position contains dates and times
                            int firstScreenPos = screenPositions.get(0);
                            
                            // Get showing dates and time slots (considering the old format might not have separate dates)
                            List<String> datesList = new ArrayList<>();
                            List<String> timeList = new ArrayList<>();
                            
                            // Process fields between image and first screen to identify proper dates and times
                            for (int i = 4; i < firstScreenPos; i++) {
                                String value = parts[i];
                                
                                // Validate if it's a proper date (YYYY-MM-DD format)
                                if (isValidDate(value)) {
                                    datesList.add(value);
                                }
                                // Validate if it's a proper time (HH:MM format)
                                else if (isValidTime(value)) {
                                    timeList.add(value);
                                }
                                // Skip any other values that are neither dates nor times
                            }
                            
                            // If no valid dates were found, use default placeholder
                            if (datesList.isEmpty()) {
                                // If we have time slots, create matching number of placeholder dates
                                if (!timeList.isEmpty()) {
                                    datesList = Collections.nCopies(timeList.size(), "Not specified");
                                } else {
                                    datesList.add("Not specified");
                                }
                            }
                            
                            // If we have dates but no times, add placeholder times
                            if (timeList.isEmpty() && !datesList.isEmpty()) {
                                timeList = Collections.nCopies(datesList.size(), "Not specified");
                            }
                            
                            // Ensure we have equal number of dates and times (use the smaller count)
                            int count = Math.min(datesList.size(), timeList.size());
                            if (count > 0) {
                                datesList = datesList.subList(0, count);
                                timeList = timeList.subList(0, count);
                            }
                            
                            // Collect screen types
                            List<String> screenList = new ArrayList<>();
                            for (int pos : screenPositions) {
                                screenList.add(parts[pos]);
                            }
                            
                            // Ensure we have enough screen values (match count of dates/times)
                            while (screenList.size() < count) {
                                // Repeat the last screen type or use "Standard" if none available
                                screenList.add(screenList.isEmpty() ? "Standard" : screenList.get(screenList.size() - 1));
                            }
                            // Trim excess screen values if needed
                            if (screenList.size() > count) {
                                screenList = screenList.subList(0, count);
                            }
                            
                            // Find prices by looking after the screen positions
                            List<Double> priceList = new ArrayList<>();
                            for (int i = screenPositions.get(screenPositions.size() - 1) + 1; i < parts.length; i++) {
                                try {
                                    if (!parts[i].isEmpty()) {
                                        priceList.add(Double.parseDouble(parts[i]));
                                    }
                                } catch (NumberFormatException e) {
                                    // Skip if not a valid price
                                }
                            }
                            
                            // Assign the collected values
                            showingDates = datesList.toArray(new String[0]);
                            timeSlots = timeList.toArray(new String[0]);
                            screens = screenList.toArray(new String[0]);
                            
                            // Assign prices based on available values
                            if (priceList.size() >= 3) {
                                pricePremium = priceList.get(0);
                                priceBoutique = priceList.get(1);
                                priceStandard = priceList.get(2);
                            } else if (priceList.size() == 2) {
                                pricePremium = priceList.get(0);
                                priceBoutique = priceList.get(1);
                            } else if (priceList.size() == 1) {
                                pricePremium = priceList.get(0);
                            }
                        } else {
                            // Fallback for completely unrecognized format
                            showingDates = new String[]{"Not available"};
                            timeSlots = new String[]{"Not available"};
                            screens = new String[]{"Standard"};
                        }
                        
                        movies.add(new Movie(title, director, mainCharacter, image, 
                            showingDates, timeSlots, screens, 
                            pricePremium, priceBoutique, priceStandard));
                    }
                } catch (Exception e) {
                    // Log the error but continue processing other movies
                    System.err.println("Error processing movie entry: " + line);
                    e.printStackTrace();
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        return movies;
    }
    
    /**
     * Validates if a string is in YYYY-MM-DD date format
     */
    private boolean isValidDate(String date) {
        // Basic format check for YYYY-MM-DD
        if (date == null || date.length() < 8) {
            return false;
        }
        
        // Check if it contains image file extensions
        if (date.toLowerCase().endsWith(".jpg") || 
            date.toLowerCase().endsWith(".jpeg") || 
            date.toLowerCase().endsWith(".png") || 
            date.toLowerCase().endsWith(".gif") || 
            date.toLowerCase().endsWith(".webp")) {
            return false;
        }
        
        // Check for date pattern (YYYY-MM-DD)
        return date.matches("\\d{4}-\\d{2}-\\d{2}");
    }
    
    /**
     * Validates if a string is in HH:MM time format
     */
    private boolean isValidTime(String time) {
        if (time == null || time.length() < 4) {
            return false;
        }
        return time.matches("\\d{1,2}:\\d{2}");
    }

    /**
     * Filter movies by search term and starting letter
     */
    public List<Movie> filterMovies(String searchTerm, String startingLetter) {
        List<Movie> allMovies = getAllMovies();
        List<Movie> filtered = new ArrayList<>();
        
        String search = searchTerm.toLowerCase();
        
        for (Movie movie : allMovies) {
            String title = movie.getTitle().toLowerCase();
            if (title.contains(search) && 
                (startingLetter.equals("all") || title.startsWith(startingLetter))) {
                filtered.add(movie);
            }
        }
        
        sortMovies(filtered);
        return filtered;
    }
    
    /**
     * Sort movies by title (case insensitive)
     */
    public void sortMovies(List<Movie> movies) {
        for (int i = 1; i < movies.size(); i++) {
            Movie key = movies.get(i);
            int j = i - 1;
            while (j >= 0 && movies.get(j).getTitle().compareToIgnoreCase(key.getTitle()) > 0) {
                movies.set(j + 1, movies.get(j));
                j--;
            }
            movies.set(j + 1, key);
        }
    }
    
    /**
     * Sort movies by showing date (newest to oldest)
     * Uses insertion sort algorithm
     */
    public void sortMoviesByDateNewestFirst(List<Movie> movies) {
        for (int i = 1; i < movies.size(); i++) {
            Movie key = movies.get(i);
            int j = i - 1;
            
            // Compare the first date of each movie (if available)
            while (j >= 0 && compareDates(movies.get(j), key) < 0) {
                movies.set(j + 1, movies.get(j));
                j--;
            }
            movies.set(j + 1, key);
        }
    }
    
    /**
     * Compare dates between two movies
     * @return positive if movie1 date is newer, negative if movie2 date is newer, 0 if equal
     */
    private int compareDates(Movie movie1, Movie movie2) {
        String[] dates1 = movie1.getShowingDates();
        String[] dates2 = movie2.getShowingDates();
        
        // If either movie has no dates, use specific handling
        if (dates1 == null || dates1.length == 0) {
            if (dates2 == null || dates2.length == 0) {
                return 0; // Both have no dates
            }
            return -1; // Only movie2 has dates, so it's "newer"
        } else if (dates2 == null || dates2.length == 0) {
            return 1; // Only movie1 has dates, so it's "newer"
        }
        
        // Find the newest date for each movie
        String newestDate1 = getNewestDate(dates1);
        String newestDate2 = getNewestDate(dates2);
        
        if (newestDate1 == null && newestDate2 == null) {
            return 0;
        } else if (newestDate1 == null) {
            return -1;
        } else if (newestDate2 == null) {
            return 1;
        }
        
        // Compare dates (format: YYYY-MM-DD)
        return newestDate2.compareTo(newestDate1); // Reverse order for newest first
    }
    
    /**
     * Gets the newest (latest) date from an array of dates
     */
    private String getNewestDate(String[] dates) {
        String newestDate = null;
        
        for (String date : dates) {
            if (isValidDate(date)) {
                if (newestDate == null || date.compareTo(newestDate) > 0) {
                    newestDate = date;
                }
            }
        }
        
        return newestDate;
    }
    
    /**
     * Gets the first valid date from an array of dates
     */
    private String getFirstValidDate(String[] dates) {
        for (String date : dates) {
            if (isValidDate(date)) {
                return date;
            }
        }
        return null;
    }
    
    /**
     * Add a new movie to the database
     */
    public void addMovie(Movie movie) throws IOException {
        File movieFile = new File(movieFilePath);
        movieFile.getParentFile().mkdirs(); // Create folders if they don't exist
        
        try (FileWriter fw = new FileWriter(movieFile, true);
             BufferedWriter bw = new BufferedWriter(fw)) {
            bw.write(movie.toCsvString() + System.lineSeparator());
        }
    }
    
    /**
     * Save uploaded image to disk
     */
    public void saveImageToDisk(InputStream inputStream, String fileName, String uploadPath) throws IOException {
        File uploadDir = new File(uploadPath);
        if (!uploadDir.exists()) uploadDir.mkdirs();

        try (FileOutputStream outputStream = new FileOutputStream(uploadPath + File.separator + fileName)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
        }
    }
} 