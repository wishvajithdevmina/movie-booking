package com.Ticket;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@WebServlet("/createTicket")
public class TicketServlet extends HttpServlet {
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        
        // Check if user is logged in
        if (session.getAttribute("username") == null) {
            response.sendRedirect("Login.jsp?error=Please login to create a ticket");
            return;
        }
        
        String username = (String) session.getAttribute("username");
        String movieName = request.getParameter("movie");
        String showDateTime = request.getParameter("date") + " " + request.getParameter("time");
        String theater = request.getParameter("theater");
        String seats = request.getParameter("seats");
        String ticketPrice = request.getParameter("price");
        
        // Get user details from users.txt
        String userEmail = "";
        String userPhone = "";
        
        try {
            String usersPath = getServletContext().getRealPath("/WEB-INF/users.txt");
            BufferedReader reader = new BufferedReader(new FileReader(usersPath));
            String line;
            
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 6 && parts[0].equals(username)) {
                    userEmail = parts[4];
                    userPhone = parts[5];
                    break;
                }
            }
            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        
        // Generate ticket ID
        String ticketId = UUID.randomUUID().toString().substring(0, 8);
        
        // Extract food items from session (payment_items and payment_prices)
        Map<String, Integer> foodCart = (Map<String, Integer>) session.getAttribute("payment_items");
        Map<String, Integer> foodPrices = (Map<String, Integer>) session.getAttribute("payment_prices");
        StringBuilder foodItemsStr = new StringBuilder();
        int orderTotal = 0;
        if (foodCart != null && foodPrices != null) {
            for (String item : foodCart.keySet()) {
                int qty = foodCart.get(item);
                int price = foodPrices.getOrDefault(item, 0);
                orderTotal += qty * price;
                if (foodItemsStr.length() > 0) foodItemsStr.append("; ");
                foodItemsStr.append(item).append(" (x").append(qty).append(") : Rs.").append(price * qty);
            }
        }
        String foodItemsField = foodItemsStr.toString();
        
        // Create ticket and write to tickets.txt
        String ticketData = ticketId + "," + username + "," + movieName + "," + 
                            showDateTime + "," + seats + "," + ticketPrice + "," + 
                            request.getParameter("date") + "," + "Confirmed" + "," +
                            userEmail + "," + userPhone + "," + foodItemsField;
        
        try {
            String ticketsPath = getServletContext().getRealPath("/WEB-INF/tickets.txt");
            File ticketsFile = new File(ticketsPath);
            boolean isNewFile = !ticketsFile.exists();
            
            FileWriter fw = new FileWriter(ticketsFile, true);
            BufferedWriter writer = new BufferedWriter(fw);
            
            if (isNewFile) {
                writer.write(ticketData);
            } else {
                writer.write("\n" + ticketData);
            }
            
            writer.close();
            
            // Store ticket info in request attributes for display
            request.setAttribute("ticketId", ticketId);
            request.setAttribute("username", username);
            request.setAttribute("movieName", movieName);
            request.setAttribute("showDateTime", showDateTime);
            request.setAttribute("theater", theater);
            request.setAttribute("seats", seats);
            request.setAttribute("ticketPrice", ticketPrice);
            request.setAttribute("userEmail", userEmail);
            request.setAttribute("userPhone", userPhone);
            request.setAttribute("foodItems", foodItemsField);
            request.setAttribute("orderTotal", orderTotal);
            
            // Forward to ticket display page
            request.getRequestDispatcher("/displayTicket.jsp").forward(request, response);
            
        } catch (IOException e) {
            e.printStackTrace();
            response.sendRedirect("error.jsp");
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }
} 