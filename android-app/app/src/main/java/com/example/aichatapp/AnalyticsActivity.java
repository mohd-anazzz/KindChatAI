
package com.example.aichatapp;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.aichatapp.network.ApiClient;
import com.example.aichatapp.network.ApiService;
import com.example.aichatapp.network.models.AnalyticsResponse;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AnalyticsActivity extends AppCompatActivity {

    // Statistics
    private TextView totalTxt;
    private TextView toxicTxt;
    private TextView blockedTxt;
    private TextView percentTxt;

    // Additional information
    private TextView frequencyTxt;
    private TextView userStatsTxt;

    // Controls
    private Button refreshBtn;
    private ProgressBar analyticsProgress;

    // Charts
    private BarChart severityBarChart;
    private PieChart moderationPieChart;

    // API
    private ApiService apiService;
    private Call<AnalyticsResponse> analyticsCall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);

        initializeViews();

        apiService = ApiClient.getApiService();

        refreshBtn.setOnClickListener(v -> fetchAnalytics());

        fetchAnalytics();
    }

    private void initializeViews() {

        totalTxt = findViewById(R.id.totalTxt);
        toxicTxt = findViewById(R.id.toxicTxt);
        blockedTxt = findViewById(R.id.blockedTxt);
        percentTxt = findViewById(R.id.percentTxt);

        frequencyTxt = findViewById(R.id.frequencyTxt);
        userStatsTxt = findViewById(R.id.userStatsTxt);

        refreshBtn = findViewById(R.id.refreshBtn);
        analyticsProgress = findViewById(R.id.analyticsProgress);

        severityBarChart = findViewById(R.id.severityBarChart);
        moderationPieChart = findViewById(R.id.moderationPieChart);

        configureCharts();
    }

    private void configureCharts() {

        // Severity bar chart configuration
        severityBarChart.getDescription().setEnabled(false);
        severityBarChart.getAxisRight().setEnabled(false);
        severityBarChart.getLegend().setEnabled(true);
        severityBarChart.setDrawGridBackground(false);
        severityBarChart.setFitBars(true);
        severityBarChart.setNoDataText("Waiting for severity data...");

        XAxis xAxis = severityBarChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);

        // Moderation pie chart configuration
        moderationPieChart.getDescription().setEnabled(false);
        moderationPieChart.setUsePercentValues(true);
        moderationPieChart.setDrawHoleEnabled(true);
        moderationPieChart.setHoleRadius(55f);
        moderationPieChart.setTransparentCircleRadius(60f);
        moderationPieChart.setCenterText("Messages");
        moderationPieChart.setCenterTextSize(16f);
        moderationPieChart.getLegend().setEnabled(true);
        moderationPieChart.setNoDataText("Waiting for moderation data...");
    }

    private void fetchAnalytics() {

        setLoading(true);

        if (analyticsCall != null) {
            analyticsCall.cancel();
        }

        analyticsCall = apiService.getAnalyticsSummary();

        analyticsCall.enqueue(new Callback<AnalyticsResponse>() {

            @Override
            public void onResponse(
                    Call<AnalyticsResponse> call,
                    Response<AnalyticsResponse> response
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                setLoading(false);

                if (!response.isSuccessful() || response.body() == null) {
                    showError("Analytics server error: " + response.code());
                    return;
                }

                AnalyticsResponse result = response.body();

                if (!result.isSuccess() || result.getSummary() == null) {
                    showError("Invalid analytics response.");
                    return;
                }

                updateDashboard(result.getSummary());
            }

            @Override
            public void onFailure(
                    Call<AnalyticsResponse> call,
                    Throwable throwable
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                setLoading(false);

                if (!call.isCanceled()) {
                    showError(
                            "Unable to connect to KindChat AI backend."
                    );
                }
            }
        });
    }

    private void updateDashboard(
            AnalyticsResponse.Summary summary
    ) {

        int total = summary.getTotalAnalyzed();
        int flagged = summary.getFlaggedMessages();

        double percentage = summary.getFlaggedPercentage();

        totalTxt.setText(
                "Total Messages Analyzed\n" + total
        );

        toxicTxt.setText(
                "Flagged Messages\n" + flagged
        );

        // Current API does not provide a blocked count.
        blockedTxt.setText(
                "Blocked Messages\nNot available"
        );

        percentTxt.setText(
                String.format(
                        java.util.Locale.getDefault(),
                        "Flagged Percentage\n%.2f%%",
                        percentage
                )
        );

        updateSeverityDistribution(
                summary.getSeverityDistribution()
        );

        setupSeverityChart(
                summary.getSeverityDistribution()
        );

        setupModerationPieChart(
                total,
                flagged
        );

        userStatsTxt.setText(
                "KindChat AI Moderation Analytics\n"
                        + "Live data retrieved from Flask backend."
        );
    }

    private void updateSeverityDistribution(
            Map<String, Integer> distribution
    ) {

        if (distribution == null || distribution.isEmpty()) {

            frequencyTxt.setText(
                    "No severity information available."
            );

            return;
        }

        StringBuilder builder = new StringBuilder();

        builder.append("Severity Breakdown\n\n");

        String[] order = {
                "low",
                "medium",
                "high",
                "critical"
        };

        for (String severity : order) {

            Integer count = distribution.get(severity);

            if (count != null) {

                builder.append(
                        severity.substring(0, 1).toUpperCase()
                                + severity.substring(1)
                );

                builder.append(" : ");
                builder.append(count);
                builder.append(" messages\n");
            }
        }

        frequencyTxt.setText(builder.toString());
    }

    private void setupSeverityChart(
            Map<String, Integer> distribution
    ) {

        if (distribution == null || distribution.isEmpty()) {

            severityBarChart.clear();
            severityBarChart.setNoDataText(
                    "No severity data available."
            );
            severityBarChart.invalidate();

            return;
        }

        ArrayList<BarEntry> entries = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();

        String[] order = {
                "low",
                "medium",
                "high",
                "critical"
        };

        for (String severity : order) {

            Integer count = distribution.get(severity);

            if (count != null) {

                entries.add(
                        new BarEntry(entries.size(), count.floatValue())
                );

                labels.add(
                        severity.substring(0, 1).toUpperCase()
                                + severity.substring(1)
                );
            }
        }

        if (entries.isEmpty()) {
            severityBarChart.clear();
            severityBarChart.invalidate();
            return;
        }

        BarDataSet dataSet = new BarDataSet(
                entries,
                "Messages by severity"
        );

        dataSet.setColor(
                Color.rgb(55, 100, 190)
        );

        dataSet.setValueTextColor(Color.DKGRAY);
        dataSet.setValueTextSize(12f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.55f);

        severityBarChart.setData(barData);

        XAxis xAxis = severityBarChart.getXAxis();

        xAxis.setValueFormatter(
                new IndexAxisValueFormatter(labels)
        );

        xAxis.setLabelCount(labels.size());
        xAxis.setGranularity(1f);

        severityBarChart.getAxisLeft().setAxisMinimum(0f);

        severityBarChart.animateY(800);
        severityBarChart.invalidate();
    }

    private void setupModerationPieChart(
            int total,
            int flagged
    ) {

        ArrayList<PieEntry> entries = new ArrayList<>();

        int nonFlagged = Math.max(0, total - flagged);

        if (flagged > 0) {
            entries.add(
                    new PieEntry(flagged, "Flagged")
            );
        }

        if (nonFlagged > 0) {
            entries.add(
                    new PieEntry(nonFlagged, "Not flagged")
            );
        }

        if (entries.isEmpty()) {

            moderationPieChart.clear();

            moderationPieChart.setNoDataText(
                    "No messages available."
            );

            moderationPieChart.invalidate();

            return;
        }

        PieDataSet dataSet = new PieDataSet(
                entries,
                "Moderation Status"
        );

        List<Integer> colors = new ArrayList<>();

        colors.add(Color.rgb(220, 53, 69));
        colors.add(Color.rgb(40, 167, 69));

        dataSet.setColors(colors);
        dataSet.setSliceSpace(3f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(13f);

        PieData pieData = new PieData(dataSet);

        moderationPieChart.setData(pieData);
        moderationPieChart.setCenterText(
                total + "\nMessages"
        );

        moderationPieChart.animateY(800);
        moderationPieChart.highlightValues(null);
        moderationPieChart.invalidate();
    }

    private void setLoading(boolean loading) {

        analyticsProgress.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        refreshBtn.setEnabled(!loading);

        refreshBtn.setText(
                loading
                        ? "Loading..."
                        : "Refresh Analytics"
        );
    }

    private void showError(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    protected void onDestroy() {

        if (analyticsCall != null) {
            analyticsCall.cancel();
        }

        super.onDestroy();
    }
}
