/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package service;

import java.util.HashMap;
import java.util.Map;

/**
 *
 * @author PC
 */
public class Result {
    private Map<String, Integer> mp = new HashMap<>();
    
    public Result(){
        // Hỗ trợ cả .jpg và .png
        mp.put("src/image/image1.jpg", 9);
        mp.put("src/image/image2.jpg", 9);
        mp.put("src/image/image3.png", 3);
        mp.put("src/image/image4.jpg", 5);
        mp.put("src/image/image5.png", 3);
        mp.put("src/image/image6.png", 5);
        mp.put("src/image/image7.png", 4);
        mp.put("src/image/image8.png", 5);
        mp.put("src/image/image9.png", 9);
        mp.put("src/image/image10.png", 6);
        mp.put("src/image/image11.png", 2);
    }
    
    public int getResult(String imagePath){
        Integer result = mp.get(imagePath);
        if (result == null) {
            System.err.println("Warning: Image path not found in Result map: " + imagePath);
            return 0; // Trả về 0 nếu không tìm thấy
        }
        return result;
    }
}
