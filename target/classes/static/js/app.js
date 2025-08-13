let stompClient = null;
let notificationSound = new Audio('/sounds/notification.mp3'); // Ensure this file exists in your static path
let userSerials = {
    tuitionSerial: null,
    hallSerial: null,
    clearanceSerial: null
};

/**
 * Connects to the WebSocket server and subscribes to serial updates.
 * Manages connection status and reconnection attempts.
 */
function connect() {
    if (stompClient && stompClient.connected) {
        console.log('Already connected.');
        return;
    }

    const socket = new SockJS('/ws');
    stompClient = Stomp.over(socket);
    stompClient.debug = null; // Disable excessive console logging

    setConnectionStatus('connecting', 'Connecting...');

    stompClient.connect({}, 
        (frame) => {
            console.log('WebSocket Connected: ' + frame);
            setConnectionStatus('connected', 'Live Connection Active');

            stompClient.subscribe('/topic/serials', (message) => {
                try {
                    const queueSerials = JSON.parse(message.body);
                    updateAllSerialDisplays(queueSerials);
                    checkAllNotifications(queueSerials);
                } catch (e) {
                    console.error("Error parsing serials message:", e);
                }
            });
        }, 
        (error) => {
            console.error('STOMP connection error: ' + error);
            setConnectionStatus('disconnected', 'Disconnected. Reconnecting...');
            setTimeout(connect, 5000); // Attempt reconnection after 5 seconds
        }
    );
}

/**
 * Loads the user's serial numbers from the server.
 */
function loadUserSerials() {
    fetch('/api/user-serials')
        .then(response => {
            if (response.ok) {
                return response.json();
            } else {
                console.log('User not authenticated or not found');
                return null;
            }
        })
        .then(user => {
            if (user) {
                userSerials.tuitionSerial = user.tuitionSerial;
                userSerials.hallSerial = user.hallSerial;
                userSerials.clearanceSerial = user.clearanceSerial;
                
                // Update the display with user's serials
                updateUserSerialDisplay('tuition', userSerials.tuitionSerial);
                updateUserSerialDisplay('hall', userSerials.hallSerial);
                updateUserSerialDisplay('clearance', userSerials.clearanceSerial);
                
                // Calculate initial estimated times
                updateAllEstimatedTimes();
            }
        })
        .catch(error => {
            console.error('Error loading user serials:', error);
        });
}

/**
 * Updates the display of user's serial number for a specific queue type.
 * @param {string} type - 'tuition', 'hall', or 'clearance'.
 * @param {number} serial - The user's serial number.
 */
function updateUserSerialDisplay(type, serial) {
    const elementId = `user${type.charAt(0).toUpperCase() + type.slice(1)}Serial`;
    const element = document.getElementById(elementId);
    if (element) {
        element.textContent = serial || '-';
    }
}

/**
 * Sets a notification target in localStorage for a given queue type.
 * @param {string} type - 'tuition', 'hall', or 'clearance'.
 */
function setNotify(type) {
    const inputId = `target${type.charAt(0).toUpperCase() + type.slice(1)}`;
    const inputElement = document.getElementById(inputId);
    
    if (!inputElement || !inputElement.value) {
        alert('Please enter a valid serial number to set a notification.');
        return;
    }
    
    const serial = parseInt(inputElement.value, 10);
    
    // Set notification in localStorage
    localStorage.setItem(`notify-${type}`, serial);
    
    // Save serial to user profile
    saveUserSerial(type, serial);
    
    alert(`Serial #${serial} set for ${type} queue. Notification will be sent when your turn approaches.`);
    inputElement.value = ''; // Clear the input after setting
}

/**
 * Saves the user's serial number to their profile.
 * @param {string} type - 'tuition', 'hall', or 'clearance'.
 * @param {number} serial - The serial number to save.
 */
function saveUserSerial(type, serial) {
    const formData = new FormData();
    formData.append('type', type);
    formData.append('serial', serial);

    fetch('/api/setSerial', {
        method: 'POST',
        body: formData
    })
    .then(response => {
        if (response.ok) {
            console.log(`${type} serial saved successfully`);
            // Update local userSerials object
            switch(type) {
                case 'tuition':
                    userSerials.tuitionSerial = serial;
                    break;
                case 'hall':
                    userSerials.hallSerial = serial;
                    break;
                case 'clearance':
                    userSerials.clearanceSerial = serial;
                    break;
            }
            // Update display
            updateUserSerialDisplay(type, serial);
            updateEstimatedTime(type, serial);
        } else {
            console.error('Failed to save serial:', response.statusText);
        }
    })
    .catch(error => {
        console.error('Error saving serial:', error);
    });
}

/**
 * Checks all queue types against their stored notification serials.
 * @param {object} currentSerials - The latest serials from the server.
 */
function checkAllNotifications(currentSerials) {
    checkAndNotify('tuition', currentSerials.tuitionFeeSerial);
    checkAndNotify('hall', currentSerials.hallFeeSerial);
    checkAndNotify('clearance', currentSerials.clearanceSerial);
}

/**
 * Checks a single queue type and triggers a notification if the current serial is close to the target.
 * @param {string} type - The queue type.
 * @param {number} currentSerial - The current serial number for this queue.
 */
function checkAndNotify(type, currentSerial) {
    const targetSerial = localStorage.getItem(`notify-${type}`);
    // Notify if target is set and current serial is within 5 numbers of the target
    if (targetSerial && Math.abs(currentSerial - parseInt(targetSerial, 10)) <= 5) {
        const message = `Your ${type} serial is approaching! Current: ${currentSerial}, Your Target: ${targetSerial}`;
        
        // Send email notification
        sendEmailNotification(type, currentSerial, parseInt(targetSerial, 10));
        
        notificationSound.play().catch(e => console.error('Audio playback failed:', e));

        if ('Notification' in window && Notification.permission === 'granted') {
            new Notification(`DIU Accounts Alert`, { body: message });
        } else {
            alert(message); // Fallback
        }

        localStorage.removeItem(`notify-${type}`); // Remove to prevent repeated alerts
    }
}

/**
 * Sends an email notification to the user when their serial is approaching.
 * @param {string} type - The queue type.
 * @param {number} currentSerial - The current serial number.
 * @param {number} targetSerial - The user's target serial number.
 */
function sendEmailNotification(type, currentSerial, targetSerial) {
    const formData = new FormData();
    formData.append('queueType', type);
    formData.append('currentSerial', currentSerial);
    formData.append('targetSerial', targetSerial);

    fetch('/api/sendNotification', {
        method: 'POST',
        body: formData
    })
    .then(response => {
        if (response.ok) {
            console.log('Email notification sent successfully');
        } else {
            console.error('Failed to send email notification:', response.statusText);
        }
    })
    .catch(error => {
        console.error('Error sending email notification:', error);
    });
}

/**
 * Updates all serial number displays on the page.
 * @param {object} queueSerials - Object containing the latest serials.
 */
function updateAllSerialDisplays(queueSerials) {
    updateDisplay('tuitionFee', queueSerials.tuitionFeeSerial);
    updateDisplay('hallFee', queueSerials.hallFeeSerial);
    updateDisplay('clearance', queueSerials.clearanceSerial);
    
    // Update estimated times when serials change
    updateAllEstimatedTimes();
}

/**
 * Updates all estimated times for each queue type.
 */
function updateAllEstimatedTimes() {
    updateEstimatedTime('tuition', userSerials.tuitionSerial);
    updateEstimatedTime('hall', userSerials.hallSerial);
    updateEstimatedTime('clearance', userSerials.clearanceSerial);
}

/**
 * Updates the estimated time display for a specific queue type using AI-powered prediction.
 * @param {string} type - 'tuition', 'hall', or 'clearance'.
 * @param {number} userSerial - The user's serial number.
 */
function updateEstimatedTime(type, userSerial) {
    if (!userSerial) {
        const elementId = `${type}EstimatedTime`;
        const element = document.getElementById(elementId);
        if (element) {
            element.textContent = 'Set your serial first';
        }
        return;
    }
    
    // Get current serial from display - handle different element IDs
    let currentSerialElementId;
    if (type === 'clearance') {
        currentSerialElementId = 'clearanceSerialDisplay';
    } else {
        currentSerialElementId = `${type}FeeSerialDisplay`;
    }
    
    const currentSerialElement = document.getElementById(currentSerialElementId);
    if (!currentSerialElement) return;
    
    const currentSerial = parseInt(currentSerialElement.textContent, 10);
    
    // Use AI-powered prediction
    fetchAIEstimatedTime(type, currentSerial, userSerial);
}

/**
 * Fetches AI-powered estimated time from the server.
 * @param {string} type - 'tuition', 'hall', or 'clearance'.
 * @param {number} currentSerial - Current queue serial.
 * @param {number} userSerial - User's serial number.
 */
function fetchAIEstimatedTime(type, currentSerial, userSerial) {
    const params = new URLSearchParams({
        queueType: type,
        currentSerial: currentSerial,
        userSerial: userSerial
    });
    
    fetch(`/api/estimated-time?${params}`)
        .then(response => {
            if (response.ok) {
                return response.text();
            } else {
                throw new Error('Failed to fetch estimated time');
            }
        })
        .then(estimatedTime => {
            // Update display
            const elementId = `${type}EstimatedTime`;
            const element = document.getElementById(elementId);
            if (element) {
                element.textContent = estimatedTime;
                
                // Add visual indicators for special cases
                if (estimatedTime.includes('lunch break')) {
                    element.classList.add('lunch-break-warning');
                } else {
                    element.classList.remove('lunch-break-warning');
                }
                
                if (estimatedTime.includes('tomorrow')) {
                    element.classList.add('next-day-warning');
                } else {
                    element.classList.remove('next-day-warning');
                }
            }
        })
        .catch(error => {
            console.error('Error fetching estimated time:', error);
            // Fallback to basic calculation
            const fallbackTime = calculateEstimatedTime(currentSerial, userSerial);
            const elementId = `${type}EstimatedTime`;
            const element = document.getElementById(elementId);
            if (element) {
                element.textContent = fallbackTime + ' (Basic calculation)';
            }
        });
}



/**
 * Calculates estimated wait time based on current and user serial numbers.
 * @param {number} currentSerial - Current queue serial.
 * @param {number} userSerial - User's serial number.
 * @returns {string} Estimated time string.
 */
function calculateEstimatedTime(currentSerial, userSerial) {
    if (userSerial <= currentSerial) {
        return 'Your turn is now or has passed!';
    }
    
    const peopleAhead = userSerial - currentSerial;
    const averageMinutesPerPerson = 3; // Same as server-side
    const estimatedMinutes = peopleAhead * averageMinutesPerPerson;
    
    if (estimatedMinutes <= 0) {
        return 'Your turn is now!';
    }
    
    return formatEstimatedTime(estimatedMinutes);
}

/**
 * Formats estimated time in a human-readable format.
 * @param {number} minutes - Total minutes.
 * @returns {string} Formatted time string.
 */
function formatEstimatedTime(minutes) {
    if (minutes < 60) {
        return `${minutes} minutes`;
    } else {
        const hours = Math.floor(minutes / 60);
        const remainingMinutes = minutes % 60;
        if (remainingMinutes === 0) {
            return `${hours} hour${hours > 1 ? 's' : ''}`;
        } else {
            return `${hours} hour${hours > 1 ? 's' : ''} ${remainingMinutes} minutes`;
        }
    }
}

/**
 * Updates a single display element and its timestamp, adding a CSS class for animation.
 * @param {string} type - e.g., 'tuitionFee'
 * @param {number} serialValue - The new serial number.
 */
function updateDisplay(type, serialValue) {
    const serialEl = document.getElementById(`${type}SerialDisplay`);
    const timeEl = document.getElementById(`${type}LastUpdated`);

    if (serialEl && serialEl.textContent !== String(serialValue)) {
        serialEl.textContent = serialValue;
        serialEl.classList.add('updated'); // Trigger animation
        setTimeout(() => serialEl.classList.remove('updated'), 600); // Reset animation class
    }
    if (timeEl) {
        timeEl.textContent = `Last updated: ${new Date().toLocaleTimeString()}`;
    }
}

/**
 * Updates the connection status indicator on the page.
 * @param {string} status - 'connecting', 'connected', or 'disconnected'.
 * @param {string} message - The text to display.
 */
function setConnectionStatus(status, message) {
    const statusElement = document.getElementById('connectionStatus');
    if (!statusElement) return;

    statusElement.classList.remove('status-connected', 'status-connecting', 'status-disconnected');
    
    let iconClass = 'fas fa-sync fa-spin';
    if (status === 'connected') iconClass = 'fas fa-check-circle';
    if (status === 'disconnected') iconClass = 'fas fa-exclamation-circle';
    
    statusElement.classList.add(`status-${status}`);
    statusElement.innerHTML = `<i class="${iconClass}"></i> <span class="status-text">${message}</span>`;
}

// --- Main Event Listener ---
document.addEventListener('DOMContentLoaded', () => {
    // Request permission for browser notifications on page load
    if ('Notification' in window && Notification.permission !== 'denied') {
        Notification.requestPermission();
    }

    // Initiate the WebSocket connection for pages that need it
    if (document.getElementById('connectionStatus')) {
        connect();
    }
    
    // Load user serials if user is authenticated
    if (document.getElementById('userTuitionSerial')) {
        loadUserSerials();
    }
    
    // Load daily statistics
    loadDailyStatistics();
    
    // Refresh statistics every 5 minutes
    setInterval(loadDailyStatistics, 5 * 60 * 1000);
});

/**
 * Fetches detailed prediction information including confidence and reasoning.
 * @param {string} type - 'tuition', 'hall', or 'clearance'.
 * @param {number} currentSerial - Current queue serial.
 * @param {number} userSerial - User's serial number.
 */
function fetchDetailedPrediction(type, currentSerial, userSerial) {
    const params = new URLSearchParams({
        queueType: type,
        currentSerial: currentSerial,
        userSerial: userSerial
    });
    
    fetch(`/api/detailed-prediction?${params}`)
        .then(response => {
            if (response.ok) {
                return response.json();
            } else {
                throw new Error('Failed to fetch detailed prediction');
            }
        })
        .then(prediction => {
            displayDetailedPrediction(type, prediction);
        })
        .catch(error => {
            console.error('Error fetching detailed prediction:', error);
        });
}

/**
 * Displays detailed prediction information in a modal or dedicated area.
 * @param {string} type - 'tuition', 'hall', or 'clearance'.
 * @param {object} prediction - The prediction object from the server.
 */
function displayDetailedPrediction(type, prediction) {
    // Create or update detailed prediction display
    let detailElement = document.getElementById(`${type}DetailedPrediction`);
    if (!detailElement) {
        detailElement = document.createElement('div');
        detailElement.id = `${type}DetailedPrediction`;
        detailElement.className = 'detailed-prediction';
        
        // Find the estimated time element and append the detailed prediction
        const estimatedTimeElement = document.getElementById(`${type}EstimatedTime`);
        if (estimatedTimeElement && estimatedTimeElement.parentNode) {
            estimatedTimeElement.parentNode.appendChild(detailElement);
        }
    }
    
    let html = `<div class="prediction-details">`;
    if (prediction.message) {
        html += `<div class="prediction-message">${prediction.message}</div>`;
    }
    if (prediction.confidence) {
        html += `<div class="prediction-confidence">Confidence: ${prediction.confidence}</div>`;
    }
    if (prediction.reasoning) {
        html += `<div class="prediction-reasoning">${prediction.reasoning}</div>`;
    }
    if (prediction.crossesLunchBreak) {
        html += `<div class="lunch-break-notice">⚠️ This time crosses lunch break (12:50 PM - 2:00 PM)</div>`;
    }
    html += `</div>`;
    
    detailElement.innerHTML = html;
}

/**
 * Fetches and displays daily statistics for all queue types.
 */
function loadDailyStatistics() {
    fetch('/api/daily-statistics')
        .then(response => {
            if (response.ok) {
                return response.json();
            } else {
                throw new Error('Failed to fetch daily statistics');
            }
        })
        .then(statistics => {
            displayDailyStatistics(statistics);
        })
        .catch(error => {
            console.error('Error fetching daily statistics:', error);
        });
}

/**
 * Displays daily statistics in a dedicated area.
 * @param {object} statistics - The statistics object from the server.
 */
function displayDailyStatistics(statistics) {
    let statsElement = document.getElementById('dailyStatistics');
    if (!statsElement) {
        statsElement = document.createElement('div');
        statsElement.id = 'dailyStatistics';
        statsElement.className = 'daily-statistics';
        
        // Find a suitable place to append the statistics
        const container = document.querySelector('.container') || document.body;
        container.appendChild(statsElement);
    }
    
    let html = `<div class="stats-container">
        <h3>📊 Today's Statistics</h3>
        <div class="stats-grid">`;
    
    if (statistics.TUITION_FEE !== undefined) {
        html += `<div class="stat-item">
            <span class="stat-label">Tuition Fee Processed:</span>
            <span class="stat-value">${statistics.TUITION_FEE}</span>
        </div>`;
    }
    
    if (statistics.HALL_FEE !== undefined) {
        html += `<div class="stat-item">
            <span class="stat-label">Hall Fee Processed:</span>
            <span class="stat-value">${statistics.HALL_FEE}</span>
        </div>`;
    }
    
    if (statistics.CLEARANCE !== undefined) {
        html += `<div class="stat-item">
            <span class="stat-label">Clearance Processed:</span>
            <span class="stat-value">${statistics.CLEARANCE}</span>
        </div>`;
    }
    
    html += `</div></div>`;
    
    statsElement.innerHTML = html;
}
