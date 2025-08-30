package com.example.t06_daniel_rodriguez_barranco;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.SettingsClient;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;

public class MainActivity extends AppCompatActivity implements SensorEventListener, OnMapReadyCallback {
    private static final int PERMISSIONS_READ_FINE_LOCATION = 100;
    private long UPDATE_INTERVAL = 10 * 1000;  /* 10 secs */
    private long FASTEST_INTERVAL = 2000; /* 2 sec */
    private FusedLocationProviderClient fusedLocationClient;
    private SupportMapFragment mapFrag;
    private LocationRequest locationRequest;
    private GoogleMap gMap;
    private LocationManager locationManager;
    private Location location;
    private Marker currentLocationMarker;
    SensorManager sensorManager;
    Sensor sensorTemp;
    Sensor sensorHumedad;
    private float valorTemp;
    private float valorHum;
    TextView txTemp;
    TextView txHumedad;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        txTemp = (TextView) findViewById(R.id.txTemp);
        txHumedad = (TextView) findViewById(R.id.txHumedad);
        // Se establece la vista de la actividad
        setContentView(R.layout.activity_main);
        // Se solicitan los permisos necesarios
        requestPermissions();
        // Se obtiene una instancia del servicio de ubicación
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        // Se obtiene una referencia al fragmento de mapa
        mapFrag = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        // Se solicita la inicialización del mapa en el fragmento
        mapFrag.getMapAsync(this);
        // Se inician las actualizaciones de ubicación
        startLocationUpdates();
        // Se obtiene una instancia del servicio de sensores
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        // Se obtienen los sensores de temperatura y humedad
        sensorTemp = sensorManager.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE);
        sensorHumedad = sensorManager.getDefaultSensor(Sensor.TYPE_RELATIVE_HUMIDITY);
        // Se registra esta actividad como oyente para los sensores de temperatura y humedad
        if (sensorTemp != null) {
            sensorManager.registerListener(this, sensorTemp, 1);
        }else{
            txTemp.setText("---");
        }
        if (sensorHumedad != null) {
            sensorManager.registerListener(this, sensorHumedad, 1);
        }else{
            txHumedad.setText("---");
        }

    }

    @Override
    protected void onStart() {
        super.onStart();
        // Se obtiene una instancia del servicio de ubicación
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        // Se comprueba si el proveedor GPS está habilitado
        final boolean gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        // Si el proveedor GPS no está habilitado, se solicita que el usuario lo habilite
        if (!gpsEnabled) {
            enableLocationSettings();
        }
    }
    // Método que inicia la actividad de configuración de ubicación
    private void enableLocationSettings() {
        Intent settingsIntent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
        startActivity(settingsIntent);
    }
    // Método que comprueba si los permisos necesarios están concedidos
    private boolean checkPermissions() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            return true;
        } else {
            requestPermissions();
            return false;
        }
    }
    // Método que solicita los permisos necesarios
    private void requestPermissions() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                PERMISSIONS_READ_FINE_LOCATION);
    }
    // Método que maneja la respuesta del usuario a la solicitud de permisos
    @Override
    public void onRequestPermissionsResult(int requestCode, String permissions[], int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode) {
            // Si la solicitud de permisos es para la ubicación precisa
            case PERMISSIONS_READ_FINE_LOCATION: {
                // Si el usuario concede el permiso, se muestra un mensaje y se inician las actualizaciones de ubicación
                if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Permiso de ubicación precisa aceptado", Toast.LENGTH_SHORT).show();
                    startLocationUpdates();
                } else {
                    // Si el usuario deniega el permiso, se muestra un mensaje
                    Toast.makeText(this, "Permiso de ubicación precisa denegado", Toast.LENGTH_SHORT).show();
                }
                return;
            }
        }
    }
    @SuppressLint("MissingPermission")
    @Override
    public void onMapReady(GoogleMap googleMap) {
        //Guardamos la referencia del mapa
        gMap = googleMap;
        //Si tenemos permiso de localización, activamos la capa de ubicación en el mapa
        if (checkPermissions()){
            googleMap.setMyLocationEnabled(true);
            //Llamamos al méodo que obtiene la última ubicación conocida
            getLastLocation();
        }
    }
    @SuppressLint("MissingPermission")
    protected void startLocationUpdates() {
        // Creamos la solicitud de ubicación para comenzar a recibir actualizaciones
        LocationRequest locationRequest = LocationRequest.create();
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
        locationRequest.setInterval(UPDATE_INTERVAL);
        locationRequest.setFastestInterval(FASTEST_INTERVAL);

        // Creamos un objeto LocationSettingsRequest usando la solicitud de ubicación
        LocationSettingsRequest.Builder builder = new LocationSettingsRequest.Builder();
        builder.addLocationRequest(locationRequest);
        LocationSettingsRequest locationSettingsRequest = builder.build();
        // Creamos un objeto SettingsClient y comprobamos la configuración de ubicación requerida
        SettingsClient settingsClient = LocationServices.getSettingsClient(this);
        settingsClient.checkLocationSettings(locationSettingsRequest);

        // Solicitamos actualizaciones de ubicación usando el objeto FusedLocationProviderClient
        fusedLocationClient.requestLocationUpdates(locationRequest, new LocationCallback() {
                    @Override
                    public void onLocationResult(LocationResult locationResult) {
                        // Cuando se recibe una nueva ubicación, llamamos al método onLocationChanged()
                        onLocationChanged(locationResult.getLastLocation());
                    }
                },Looper.myLooper());
    }

    public void onLocationChanged(Location location) {
        // Creamos un objeto LatLng usando la ubicación actual
        LatLng latLng = new LatLng(location.getLatitude(), location.getLongitude());
        // Movemos la cámara del mapa para centrarla en la nueva ubicación
        gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16.0f));
        if (currentLocationMarker == null) {
            // Si aún no hay un marcador en la ubicación actual, lo creamos
            currentLocationMarker = gMap.addMarker(new MarkerOptions().position(latLng).title("Ubicación actual"));
        } else {
            // Si ya existe un marcador en la ubicación actual, actualizamos su posición
            currentLocationMarker.setPosition(latLng);
        }
    }

   @SuppressLint("MissingPermission")
    public void getLastLocation() {
       // Obtener la última ubicación conocida utilizando el nuevo SDK de Google Play Services (v11+)
        fusedLocationClient.getLastLocation().addOnSuccessListener(new OnSuccessListener<Location>() {
                    @Override
                    public void onSuccess(Location location) {
                        // La ubicación GPS puede ser nula si el GPS está apagado
                        if (location != null) {
                            onLocationChanged(location);
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("MapDemoActivity", "Error al acceder a la última ubicación del GPS");
                        e.printStackTrace();
                    }
                });
    }
    @Override
    public void onSensorChanged(SensorEvent sensorEvent) {

        txTemp = (TextView) findViewById(R.id.txTemp);
        txHumedad = (TextView) findViewById(R.id.txHumedad);
        if (sensorEvent.sensor.getType() == Sensor.TYPE_AMBIENT_TEMPERATURE) {
            // Obtener el valor de la temperatura ambiental y mostrarlo en el TextView
            valorTemp = sensorEvent.values[0];
            txTemp.setText(String.format("%.1f ºC", valorTemp));
        }
        if (sensorEvent.sensor.getType() == Sensor.TYPE_RELATIVE_HUMIDITY) {
            // Obtener el valor de la humedad relativa y mostrarlo en su TextView
            valorHum = sensorEvent.values[0];
            txHumedad.setText(String.format("%.1f %%", valorHum));
        }
    }
    @Override
    public void onAccuracyChanged(Sensor sensor, int i) {
        // Este método se llama cuando cambia la precisión del sensor, pero en este caso no se utiliza
    }
    @Override
    protected void onPause() {
        super.onPause();
        // Desregistrar los listeners de los sensores para ahorrar recursos
        sensorManager.unregisterListener(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Registrar los listeners de los sensores al reanudar la actividad
        sensorManager.registerListener(this, sensorTemp, SensorManager.SENSOR_DELAY_NORMAL);
        sensorManager.registerListener(this, sensorHumedad, SensorManager.SENSOR_DELAY_NORMAL);
    }

}