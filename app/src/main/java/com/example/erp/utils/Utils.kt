package com.example.erp.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.erp.data.Product

fun convertArabicToEnglishNumbers(input: String): String {
    return input.replace('٠', '0').replace('١', '1').replace('٢', '2')
        .replace('٣', '3').replace('٤', '4').replace('٥', '5')
        .replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
}

fun shareProducts(context: Context, products: List<Product>) {
    val imageUris = ArrayList<Uri>()
    val textBuilder = StringBuilder()
    textBuilder.append("🛍️ *عرض المنتجات:*\n\n")

    products.forEach { product ->
        textBuilder.append("📌 اسم الصنف: ${product.name}\n")
        if (product.salePrice > 0) textBuilder.append("💰 السعر: ${product.salePrice} ر.ي\n")
        textBuilder.append("-------------------\n")
        
        if (product.imageUri != null) {
            imageUris.add(Uri.parse(product.imageUri))
        }
    }

    val intent = if (imageUris.isNotEmpty()) {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, imageUris)
            putExtra(Intent.EXTRA_TEXT, textBuilder.toString())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, textBuilder.toString())
        }
    }

    intent.setPackage("com.whatsapp")
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        intent.setPackage(null)
        context.startActivity(Intent.createChooser(intent, "مشاركة عبر"))
    }
}
