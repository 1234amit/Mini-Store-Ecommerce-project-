package com.example.mini_store.controller;

import com.example.mini_store.DTOS.ApiMessage;
import com.example.mini_store.DTOS.CreateProductRequest;
import com.example.mini_store.Entity.Product;
import com.example.mini_store.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class productController {
    @Autowired
    private ProductService productService;

    @GetMapping("/products")
    public ResponseEntity<List<Product>> getProducts(){
        return new ResponseEntity<>(productService.getAllProducts(), HttpStatus.ACCEPTED);
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<Product> getProduct(@PathVariable int id){
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @GetMapping("/products/{productId}/images")
    public ResponseEntity<List<String>> getImages(@PathVariable int productId) {
        return ResponseEntity.ok(productService.getImagesByProductId(productId));
    }




    @PostMapping(
            value = "/products",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Product> create(
            @RequestPart("data") CreateProductRequest data,               // << JSON part name must be "data"
            @RequestPart(value = "images", required = false)
            List<MultipartFile> images) throws IOException {

        Product saved = productService.create(data, images);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }


    @PutMapping(value = "/products/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Product> update(
            @PathVariable int id,
            @RequestPart("data") CreateProductRequest data,
            @RequestPart(value = "images", required = false) List<MultipartFile> images,
            @RequestPart(value = "replaceImages", required = false) Boolean replaceImages
    ) throws IOException {

        boolean replace = Boolean.TRUE.equals(replaceImages); // default false
        Product updated = productService.update(id, data, images, replace);
        return ResponseEntity.ok(updated);
    }

    /** PATCH – JSON only; fields non-null in body are applied. Images unchanged. */
    @PatchMapping(value = "/products/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Product> patch(@PathVariable int id,
                                         @RequestBody CreateProductRequest data)
    {
        return ResponseEntity.ok(productService.patch(id, data));
    }
    /** DELETE an image from a product by URL (optional helper). */
    @DeleteMapping("/products/{id}/images")
    public ResponseEntity<Void> removeImage(
            @PathVariable int id,
            @RequestParam("url") String imageUrl
    ) {
        productService.removeImage(id, imageUrl);
        return ResponseEntity.noContent().build();
    }

    /** DELETE product. */
    @DeleteMapping("/products/{id}")
    public ResponseEntity<ApiMessage> delete(@PathVariable int id) {
        productService.delete(id);
        return ResponseEntity.ok(new ApiMessage("Product " + id + " deleted successfully"));
    }

}


