package net.lab.dto;

public class TokopediaProduct {
    private String id;
    private String name;
    private String url;
    private TokopediaPrice price;

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public TokopediaPrice getPrice() { return price; }
    public void setPrice(TokopediaPrice price) { this.price = price; }
}