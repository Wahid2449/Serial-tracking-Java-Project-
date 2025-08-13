# Gemini API Integration Setup Guide

## Overview

This guide explains how to set up and use the Gemini API integration for AI-powered time predictions in the Accounts Serial Tracker application.

## New Features Added

1. **AI-Powered Time Predictions**: Uses Google's Gemini AI to provide intelligent time estimates
2. **Historical Data Analysis**: Learns from past queue processing patterns
3. **Lunch Break Awareness**: Considers 12:50 PM - 2:00 PM lunch break in predictions
4. **Office Hours Compliance**: Ensures predictions respect 8 AM - 5 PM office hours
5. **Daily Statistics Tracking**: Monitors processed serials and average processing times
6. **Confidence Levels**: Provides confidence scores for predictions
7. **Fallback System**: Gracefully falls back to basic calculations if AI is unavailable

## Setup Instructions

### Step 1: Get Gemini API Key

1. Go to [Google AI Studio](https://makersuite.google.com/app/apikey)
2. Sign in with your Google account
3. Click "Create API Key"
4. Copy the generated API key

### Step 2: Configure Application

1. Open `src/main/resources/application.properties`
2. Uncomment and update the Gemini API configuration:

```properties
# Gemini API Configuration
gemini.api.key=YOUR_ACTUAL_API_KEY_HERE
gemini.api.url=https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent
```

### Step 3: Verify Setup

1. Start the application: `mvn spring-boot:run`
2. Check the console logs for any Gemini-related errors
3. Test the application by setting a serial and checking the estimated time

## How It Works

### AI Prediction Process

1. **Data Collection**: The system tracks processing times and daily statistics
2. **Historical Analysis**: Retrieves past 7 days of data for each queue type
3. **Prompt Generation**: Creates detailed prompts for Gemini AI including:
   - Current queue situation
   - Historical processing patterns
   - Office hours and lunch break constraints
4. **AI Analysis**: Gemini AI analyzes the data and provides structured predictions
5. **Response Parsing**: Extracts prediction details from AI response
6. **Fallback**: Uses basic calculation if AI fails

### Prediction Factors

The AI considers:
- **Historical Processing Times**: Average time per serial from past data
- **Queue Type Differences**: Different processing speeds for tuition, hall, clearance
- **Time of Day**: Peak hours vs. slower periods
- **Lunch Break Impact**: 12:50 PM - 2:00 PM break
- **Office Hours**: 8 AM - 5 PM working hours
- **Current Queue Position**: People ahead in line

## API Endpoints

### New Endpoints

1. **GET /api/estimated-time**
   - Parameters: `queueType`, `currentSerial`, `userSerial`
   - Returns: AI-powered time prediction string

2. **GET /api/detailed-prediction**
   - Parameters: `queueType`, `currentSerial`, `userSerial`
   - Returns: Detailed TimePrediction object with confidence and reasoning

3. **GET /api/daily-statistics**
   - Returns: Daily processed counts for all queue types

### Example Usage

```bash
# Get AI-powered time estimate
curl "http://localhost:8080/api/estimated-time?queueType=tuition&currentSerial=10&userSerial=25"

# Get detailed prediction
curl "http://localhost:8080/api/detailed-prediction?queueType=hall&currentSerial=5&userSerial=15"

# Get daily statistics
curl "http://localhost:8080/api/daily-statistics"
```

## Configuration Options

### Office Hours
- **Start Time**: 8:00 AM (configurable in `TimeEstimationService`)
- **End Time**: 5:00 PM (configurable in `TimeEstimationService`)

### Lunch Break
- **Start**: 12:50 PM (configurable in `TimeEstimationService`)
- **End**: 2:00 PM (configurable in `TimeEstimationService`)

### AI Settings
- **Model**: gemini-pro
- **Historical Data**: Last 7 days
- **Fallback Time**: 5 minutes per person

## Database Schema

### DailyStatistics Table
```sql
CREATE TABLE daily_statistics (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    date DATE NOT NULL,
    queue_type VARCHAR(20) NOT NULL,
    total_serials_processed INTEGER DEFAULT 0,
    average_time_per_serial_minutes DOUBLE DEFAULT 0.0,
    peak_hour_start INTEGER,
    peak_hour_end INTEGER,
    lunch_break_impact_minutes INTEGER DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

## Frontend Features

### Visual Indicators
- **Lunch Break Warning**: Orange color and pulse animation
- **Next Day Warning**: Red color and pulse animation
- **AI Confidence**: Color-coded confidence levels

### Daily Statistics Display
- Real-time statistics for each queue type
- Auto-refresh every 5 minutes
- Responsive grid layout

## Troubleshooting

### Common Issues

1. **API Key Not Configured**
   - Error: "Gemini API key not configured"
   - Solution: Add your API key to `application.properties`

2. **API Call Failures**
   - Error: "Gemini API call failed"
   - Solution: Check internet connection and API key validity

3. **JSON Parsing Errors**
   - Error: "Failed to parse Gemini response"
   - Solution: System will automatically fall back to basic calculation

4. **Database Connection Issues**
   - Error: Hibernate/JPA errors
   - Solution: Check database configuration and connectivity

### Debug Mode

Enable detailed logging by adding to `application.properties`:
```properties
logging.level.com.university.accountstracker.service.GeminiService=DEBUG
```

## Performance Considerations

### Optimization Tips
1. **Caching**: Consider implementing Redis for caching frequent predictions
2. **Rate Limiting**: Implement rate limiting for API calls
3. **Batch Processing**: Group multiple predictions for efficiency
4. **Connection Pooling**: Optimize database connection pool

### Monitoring
- Monitor API response times
- Track prediction accuracy
- Monitor database performance
- Watch for API quota limits

## Security Notes

1. **API Key Protection**: Never commit API keys to version control
2. **Environment Variables**: Use environment variables for production
3. **Input Validation**: All user inputs are validated
4. **Rate Limiting**: Consider implementing rate limiting for production

## Future Enhancements

### Potential Improvements
1. **Machine Learning**: Train custom models on historical data
2. **Real-time Updates**: WebSocket updates for live predictions
3. **Multi-language Support**: Support for multiple languages
4. **Advanced Analytics**: Detailed queue analytics and insights
5. **Mobile App**: Native mobile application with push notifications

### Integration Possibilities
1. **Calendar Integration**: Add predictions to user calendars
2. **SMS Notifications**: Text message alerts
3. **Social Media**: Share queue status on social platforms
4. **Analytics Dashboard**: Admin dashboard with detailed metrics

## Support

For issues or questions:
1. Check the troubleshooting section above
2. Review application logs for detailed error messages
3. Verify API key configuration
4. Test with basic calculations first

## License

This integration uses Google's Gemini API. Please review Google's terms of service and usage policies.
