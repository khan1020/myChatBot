package com.example.chatbot3interface;

import androidx.appcompat.app.AppCompatActivity;
import android.app.ProgressDialog;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;
import android.os.AsyncTask;
import okhttp3.*;
import org.json.JSONObject;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    EditText userQuery;
    Button sendBtn;
    TextView answerView;
    ProgressDialog progressDialog;

    OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

//        previous api
//    String BASE_URL = "http://192.168.193.218:5000/ask";
      String BASE_URL = "https://bca9fc811aee.ngrok-free.app/ask";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        userQuery = findViewById(R.id.userQuery);
        sendBtn = findViewById(R.id.sendBtn);
        answerView = findViewById(R.id.answerView);
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Processing...");
        progressDialog.setCancelable(false);

        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String question = userQuery.getText().toString().trim();
                if (question.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Enter a question", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!isNetworkAvailable()) {
                    Toast.makeText(MainActivity.this, "No internet connection!", Toast.LENGTH_SHORT).show();
                    return;
                }

                sendQueryToServer(question);
            }
        });
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo networkInfo = cm.getActiveNetworkInfo();
        return networkInfo != null && networkInfo.isConnected();
    }

    private void sendQueryToServer(String query) {
        progressDialog.show();

        JSONObject json = new JSONObject();
        try {
            json.put("query", query);
        } catch (Exception e) {
            e.printStackTrace();
        }

        RequestBody body = RequestBody.create(
                json.toString(), MediaType.get("application/json; charset=utf-8"));

        Request request = new Request.Builder()
                .url(BASE_URL)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("NETWORK_ERROR", "Request failed: " + e.getMessage());
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    answerView.setText("Network error: " + e.getMessage());
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                runOnUiThread(() -> progressDialog.dismiss());

                if (response.isSuccessful()) {
                    try {
                        String responseBody = response.body().string();
                        JSONObject jsonResponse = new JSONObject(responseBody);
                        String answer = jsonResponse.getString("answer");

                        runOnUiThread(() -> answerView.setText(answer));
                    } catch (Exception e) {
                        runOnUiThread(() -> answerView.setText("Error parsing response"));
                    }
                } else {
                    runOnUiThread(() ->
                            answerView.setText("Server error: " + response.code()));
                }
            }
        });
    }
}