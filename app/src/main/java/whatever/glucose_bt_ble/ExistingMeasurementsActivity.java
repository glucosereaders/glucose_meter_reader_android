package whatever.glucose_bt_ble;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

public class ExistingMeasurementsActivity extends Activity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.existing_measurements);

        try (FileOutputStream fos = this.openFileOutput("test.txt", Context.MODE_PRIVATE)) {
            String jalla = "jalla";
            fos.write(jalla.getBytes());
            fos.close();
            // Optional: inform the user
            // Toast.makeText(context, "File saved to internal storage", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Log.e("ExistingMeasurementsActivity", "failed to write to file", e);
            // Handle the exception, perhaps show an error message
        }


        try {
            GMMeasurement measurement1 = new GMMeasurement("123213", 8.7F, null);
            GMMeasurement measurement2 = new GMMeasurement("3213", 18.7F, "wtf");
            GMDevice device = new GMDevice("123", "jalla", new ArrayList<>(List.of(measurement1, measurement2)));
            GMDeviceMeasurements measurements = new GMDeviceMeasurements(List.of(device));
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            OutputStreamWriter outputStreamWriter = new OutputStreamWriter(openFileOutput("test2.txt", Context.MODE_PRIVATE));
            outputStreamWriter.write(gson.toJson(measurements));
            outputStreamWriter.close();
        } catch (IOException e) {
            Log.e("ExistingMeasurementsActivity", "failed to write to file", e);
        }

        try {
            InputStream inputStream = openFileInput("test2.txt");

            if (inputStream != null ) {
                InputStreamReader inputStreamReader = new InputStreamReader(inputStream);
                BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
                String receiveString = "";
                StringBuilder stringBuilder = new StringBuilder();

                while ( (receiveString = bufferedReader.readLine()) != null ) {
                    stringBuilder.append(receiveString);
                }

                inputStream.close();
                Log.d("ExistingMeasurementsActivity", "Read: " + stringBuilder.toString());
            }
        } catch (FileNotFoundException e) {
            Log.e("ExistingMeasurementsActivity", "File not found: " + e.toString());
        } catch (IOException e) {
            Log.e("ExistingMeasurementsActivity", "Can not read file: " + e.toString());
        }




    }
}
