package com.example.mini_store.service;

import com.example.mini_store.DTOS.CreateProductRequest;
import com.example.mini_store.Entity.Product;
import com.example.mini_store.repo.ProductRepo;
import com.example.mini_store.storage.FileStorage;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;


import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Service
public class ProductService {
    @Autowired
    private ProductRepo productRepo;
    private final FileStorage storage;   // <— ADD THIS

    @Transactional(readOnly = true)
    public List<Product> getAllProducts(){
        return productRepo.findAllWithImages();
    }

    //get product by id
    @Transactional(readOnly = true)
    public Product getProductById(int id){
        return productRepo.findWithImagesById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    public ProductService(ProductRepo productRepo, FileStorage storage) {
        this.productRepo = productRepo;
        this.storage = storage;
    }

    @Transactional(readOnly = true)
    public List<String> getImagesByProductId(int id) {
        Product p = productRepo.findWithImagesById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));
        // images are initialized because of fetch join
        return new ArrayList<>(p.getImages());
    }


    //product create
    public Product create(CreateProductRequest req, List<MultipartFile> images){
        try{
            Product p = new Product();
            p.setName(req.getName());
            p.setDescription(req.getDescription());
            p.setBrand(req.getBrand());
            p.setPrice(req.getPrice());
            p.setCategory(req.getCategory());
            p.setReleaseDate(req.getReleaseDate());
            p.setProductAvailable(req.isProductAvailable());
            p.setStockQuantity(req.getStockQuantity());

            // save product first to get id
            p = productRepo.save(p);

            if (images != null) {
                for (MultipartFile img : images) {
                    if (img.isEmpty()) continue;
                    // simple validation
                    String ct = img.getContentType();
                    if (ct == null || !ct.startsWith("image/")) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only image files allowed");
                    }
                    String url = storage.saveProductImage(p.getId(), img);
                    p.getImages().add(url);
                }
            }
            return productRepo.save(p);

        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store image", ex);
        }
    }


    @Transactional
    public Product update(int id, CreateProductRequest req, List<MultipartFile> images, boolean replaceImages){
        Product p = productRepo.findWithImagesById(id).orElseThrow(()->new EntityNotFoundException("product not found" + id));

        p.setName(req.getName());
        p.setDescription(req.getDescription());
        p.setBrand(req.getBrand());
        p.setPrice(req.getPrice());
        p.setCategory(req.getCategory());
        p.setReleaseDate(req.getReleaseDate());
        p.setProductAvailable(req.isProductAvailable());
        p.setStockQuantity(req.getStockQuantity());

        try {
            if (replaceImages) {
                // delete files on disk and clear URLs
                storage.deleteProductFolder(id);
                p.getImages().clear();
            }

            if (images != null) {
                for (MultipartFile img : images) {
                    if (img == null || img.isEmpty()) continue;
                    String ct = img.getContentType();
                    if (ct == null || !ct.startsWith("image/")) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only image files allowed");
                    }
                    String url = storage.saveProductImage(id, img);
                    p.getImages().add(url);
                }
            }

            return productRepo.save(p);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store image", e);
        }

    }

    @Transactional
    public Product patch(int id, CreateProductRequest req) {
        Product p = productRepo.findWithImagesById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));

        if (req.getName() != null) p.setName(req.getName());
        if (req.getDescription() != null) p.setDescription(req.getDescription());
        if (req.getBrand() != null) p.setBrand(req.getBrand());
        if (req.getPrice() != null) p.setPrice(req.getPrice());
        if (req.getCategory() != null) p.setCategory(req.getCategory());
        if (req.getReleaseDate() != null) p.setReleaseDate(req.getReleaseDate());
        if (req.isProductAvailable() != null) p.setProductAvailable(req.isProductAvailable());
        if (req.getStockQuantity() != null) p.setStockQuantity(req.getStockQuantity());

        Product saved = productRepo.save(p);

        // force initialization while the transaction is still open
        saved.getImages().size();   // or Hibernate.initialize(saved.getImages());

        return saved;
    }


    /** Remove a single image URL from product and delete file if local. */
    @Transactional
    public void removeImage(int id, String imageUrl) {
        Product p = productRepo.findWithImagesById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));

        boolean removed = false;
        for (Iterator<String> it = p.getImages().iterator(); it.hasNext();) {
            String url = it.next();
            if (url.equals(imageUrl)) {
                it.remove();
                removed = true;
                break;
            }
        }
        if (removed) {
            storage.deleteProductImageByUrl(imageUrl); // no-op if not local
            productRepo.save(p);
        } else {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found on product");
        }
    }

    /** Delete product and its images from disk. */
    @Transactional
    public void delete(int id) {
        Product p = productRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));

        productRepo.delete(p);
        storage.deleteProductFolder(id); // clean local files
    }
}
