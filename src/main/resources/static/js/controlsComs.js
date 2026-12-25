//BathroomFan

function showBFan(message) {
    if (message.bathFan1) {
        document.getElementById("sendBFOn1").classList.add('active');
        document.getElementById("sendBFOff1").classList.remove('active');
    } else {
        document.getElementById("sendBFOff1").classList.add('active');
        document.getElementById("sendBFOn1").classList.remove('active');
    }
    if (message.bathFan2) {
        document.getElementById("sendBFOn2").classList.add('active');
        document.getElementById("sendBFOff2").classList.remove('active');
    } else {
        document.getElementById("sendBFOff2").classList.add('active');
        document.getElementById("sendBFOn2").classList.remove('active');
    }
    document.getElementById("bathTemp1").textContent = message.bathTemp1;
    document.getElementById("bathTemp2").textContent = message.bathTemp2;
    document.getElementById("bathHum1").textContent = message.bathHum1;
    document.getElementById("bathHum2").textContent = message.bathHum2;
    if (message.auto1) document.getElementById("sendBFAuto1").classList.add('active');
    else document.getElementById("sendBFAuto1").classList.remove('active');
    if (message.auto2) document.getElementById("sendBFAuto2").classList.add('active');
    else document.getElementById("sendBFAuto2").classList.remove('active');
    const el1 = document.getElementById("bth-hum-min");
    if (el1.value != message.minHum1) el1.value = message.minHum1;
    const el2 = document.getElementById("bth-hum-max");
    if (el2.value != message.maxHum1) el2.value = message.maxHum1;
    const el3 = document.getElementById("bth-hum-min2");
    if (el3.value != message.minHum2) el3.value = message.minHum2;
    const el4 = document.getElementById("bth-hum-max2");
    if (el4.value != message.maxHum2) el4.value = message.maxHum2;
}

function sendBF(fan, mode) {
    let data = [0, 0];
    data[fan] = mode;
    const payload = {modeFan: data};
    stompClient.send("/app/client/bathroomFan", {}, JSON.stringify(payload));
}

function updateFanTriggers(value, variable) {
    const payload = {[variable]: value};
    stompClient.send("/app/client/bathroomFan", {}, JSON.stringify(payload));
}


/* ════════════════
           DOOR LOCK
        ════════════════ */
function getParams() {
    return {
        acc: Number(document.getElementById('param-acc').value),
        minSpeed: Number(document.getElementById('param-minSpeed').value),
        maxSpeed: Number(document.getElementById('param-maxSpeed').value),
        i11: Number(document.getElementById('param-i11').value),
        i12: Number(document.getElementById('param-i12').value),
        i21: Number(document.getElementById('param-i21').value),
        i22: Number(document.getElementById('param-i22').value),
        i31: Number(document.getElementById('param-i31').value),
        i32: Number(document.getElementById('param-i32').value)
    };
}

function getParamsU() {
    return {
        acc: Number(document.getElementById('param-acc').value),
        minSpeed: Number(document.getElementById('param-minSpeed').value),
        maxSpeed: Number(document.getElementById('param-maxSpeed').value),
        i11: Number(document.getElementById('param-u11').value),
        i12: Number(document.getElementById('param-u12').value),
        i21: Number(document.getElementById('param-u21').value),
        i22: Number(document.getElementById('param-u22').value),
        i31: Number(document.getElementById('param-u31').value),
        i32: Number(document.getElementById('param-u32').value)
    };
}

function sendlock() {
    stompClient.send("/app/client/doorlock", {}, JSON.stringify({'move': 2162, ...getParamsU()}));
}

function sendunlock() {
    stompClient.send("/app/client/doorlock", {}, JSON.stringify({'move': 11762, ...getParams()}));
}

function showDoorlock(message) {
    document.getElementById("position").textContent = message.position;
    const lockIcon = document.getElementById("lockIcon")
    const lockState = document.getElementById("lockState")
    const lockSub = document.getElementById("lockSub")
    const unlockBtn = document.getElementById("unlockBtn")
    const lockBtn = document.getElementById("lockBtn")
    if (message.door) document.getElementById("openState").textContent = 'ОТВОРЕНА'
    else document.getElementById("openState").textContent = 'ЗАТВОРЕНА'
    if (message.position > 11000) {      //unlocked
        lockIcon.style.color = 'rgba(255,130,80,0.85)';
        lockIcon.style.filter = 'drop-shadow(0 0 12px rgba(255,100,60,0.5))';
        lockState.textContent = 'ОТКЛЮЧЕНА';
        lockState.style.color = 'rgba(255,150,80,0.95)';
        lockSub.textContent = 'Последна промяна: точно сега';
        //lockBtn.disabled = false;
        //unlockBtn.disabled = true;
    } else if (message.position < 2300) {  //locked
        lockIcon.style.color = 'rgba(0,255,200,0.75)';
        lockIcon.style.filter = 'drop-shadow(0 0 12px rgba(0,255,200,0.5))';
        lockState.textContent = 'ЗАКЛЮЧЕНА';
        lockState.style.color = 'rgba(0,255,200,0.85)';
        lockSub.textContent = 'Последна промяна: точно сега';
        //lockBtn.disabled = true;
        //unlockBtn.disabled = false;
    }
}

function getLockPositions() {
    fetch('/doorlock/variables')
        .then(response => {
            if (!response.ok) {
                throw new Error("Network response was not ok");
            }
            return response.json(); // parse JSON
        })
        .then(data => {
                console.log("Received doorlock positions:", data);
                const card = document.getElementById("param-i32");
                if (card) {
                    console.log("doorlock rendered");
                    document.getElementById("param-acc").value = data.lock.acc;
                    document.getElementById("param-minSpeed").value = data.lock.minSpeed;
                    document.getElementById("param-maxSpeed").value = data.lock.maxSpeed;
                    document.getElementById("param-u11").value = data.lock.i11;
                    document.getElementById("param-u12").value = data.lock.i12;
                    document.getElementById("param-u21").value = data.lock.i21;
                    document.getElementById("param-u22").value = data.lock.i22;
                    document.getElementById("param-u31").value = data.lock.i31;
                    document.getElementById("param-u32").value = data.lock.i32;
                    document.getElementById("param-i11").value = data.unlock.i11;
                    document.getElementById("param-i12").value = data.unlock.i12;
                    document.getElementById("param-i21").value = data.unlock.i21;
                    document.getElementById("param-i22").value = data.unlock.i22;
                    document.getElementById("param-i31").value = data.unlock.i31;
                    document.getElementById("param-i32").value = data.unlock.i32;

                } else {
                    console.log(`position is not currently rendered in the SPA. UI skip applied.`);
                }
            }
        )
        .catch(error => {
            console.error("Fetch error:", error);
        });
}


/* ════════════════
           PRESENCE
        ════════════════ */
let movingGateEnergy = [[], [], [], [], []];
let stationaryGateEnergy = [[], [], [], [], []];

function showOutsideLight(message) {
    document.getElementById("pres-light5").textContent = message.lightValue;
}


function showPresenceValues(message) {
    for (let i = 0; i < 9; i++) {
        document.getElementById(message.id + "-m" + i + "-now").textContent = message.movingGateEnergy[i];
        document.getElementById(message.id + "-s" + i + "-now").textContent = message.stationaryGateEnergy[i];
        if (movingGateEnergy[message.id][i] < message.movingGateEnergy[i] || movingGateEnergy[message.id][i] === undefined) {
            movingGateEnergy[message.id][i] = message.movingGateEnergy[i];
        }
        if (stationaryGateEnergy[message.id][i] < message.stationaryGateEnergy[i] || stationaryGateEnergy[message.id][i] === undefined) {
            stationaryGateEnergy[message.id][i] = message.stationaryGateEnergy[i];
        }
        document.getElementById(message.id + "-m" + i + "-max").textContent = movingGateEnergy[message.id][i];
        document.getElementById(message.id + "-s" + i + "-max").textContent = stationaryGateEnergy[message.id][i];
    }
    //console.log("Moving gate energy: ", movingGateEnergy);
    for (let i = 0; i < 5; i++) {
        const doto = document.getElementById("dot-o" + i);
        if (!doto) return;
        doto.classList.toggle('online', message.roomOccupancy[i]);
        doto.classList.toggle('offline', !message.roomOccupancy[i]);
    }
    const dotm = document.getElementById("dot-m" + message.id);
    if (!dotm) return;
    dotm.classList.toggle('online', message.motionDetected);
    dotm.classList.toggle('offline', !message.motionDetected);
    const dots = document.getElementById("dot-s" + message.id);
    if (!dots) return;
    dots.classList.toggle('online', message.stationaryDetected);
    dots.classList.toggle('offline', !message.stationaryDetected);
    document.getElementById("pres-light" + message.id).textContent = message.lightSensor;
}

function getPresenceVariables() {
    fetch('/presence/variables')  // your backend endpoint
        .then(response => {
            if (!response.ok) {
                throw new Error("Network response was not ok");
            }
            return response.json(); // parse JSON
        })
        .then(data => {
                console.log("Received presence variables:", data);
                const card = document.getElementById("0-m0");
                if (card) {
                    console.log("presence variables rendered");
                    document.getElementById("0-m0").value = data.configLivingroom.m0;
                    document.getElementById("0-m1").value = data.configLivingroom.m1;
                    document.getElementById("0-m2").value = data.configLivingroom.m2;
                    document.getElementById("0-m3").value = data.configLivingroom.m3;
                    document.getElementById("0-m4").value = data.configLivingroom.m4;
                    document.getElementById("0-m5").value = data.configLivingroom.m5;
                    document.getElementById("0-m6").value = data.configLivingroom.m6;
                    document.getElementById("0-m7").value = data.configLivingroom.m7;
                    document.getElementById("0-m8").value = data.configLivingroom.m8;
                    document.getElementById("1-m0").value = data.configBedroom.m0;
                    document.getElementById("1-m1").value = data.configBedroom.m1;
                    document.getElementById("1-m2").value = data.configBedroom.m2;
                    document.getElementById("1-m3").value = data.configBedroom.m3;
                    document.getElementById("1-m4").value = data.configBedroom.m4;
                    document.getElementById("1-m5").value = data.configBedroom.m5;
                    document.getElementById("1-m6").value = data.configBedroom.m6;
                    document.getElementById("1-m7").value = data.configBedroom.m7;
                    document.getElementById("1-m8").value = data.configBedroom.m8;
                    document.getElementById("2-m0").value = data.configBathroom.m0;
                    document.getElementById("2-m1").value = data.configBathroom.m1;
                    document.getElementById("2-m2").value = data.configBathroom.m2;
                    document.getElementById("2-m3").value = data.configBathroom.m3;
                    document.getElementById("2-m4").value = data.configBathroom.m4;
                    document.getElementById("2-m5").value = data.configBathroom.m5;
                    document.getElementById("2-m6").value = data.configBathroom.m6;
                    document.getElementById("2-m7").value = data.configBathroom.m7;
                    document.getElementById("2-m8").value = data.configBathroom.m8;
                    document.getElementById("3-m0").value = data.configKitchen.m0;
                    document.getElementById("3-m1").value = data.configKitchen.m1;
                    document.getElementById("3-m2").value = data.configKitchen.m2;
                    document.getElementById("3-m3").value = data.configKitchen.m3;
                    document.getElementById("3-m4").value = data.configKitchen.m4;
                    document.getElementById("3-m5").value = data.configKitchen.m5;
                    document.getElementById("3-m6").value = data.configKitchen.m6;
                    document.getElementById("3-m7").value = data.configKitchen.m7;
                    document.getElementById("3-m8").value = data.configKitchen.m8;
                    document.getElementById("4-m0").value = data.configHallway.m0;
                    document.getElementById("4-m1").value = data.configHallway.m1;
                    document.getElementById("4-m2").value = data.configHallway.m2;
                    document.getElementById("4-m3").value = data.configHallway.m3;
                    document.getElementById("4-m4").value = data.configHallway.m4;
                    document.getElementById("4-m5").value = data.configHallway.m5;
                    document.getElementById("4-m6").value = data.configHallway.m6;
                    document.getElementById("4-m7").value = data.configHallway.m7;
                    document.getElementById("4-m8").value = data.configHallway.m8;
                    document.getElementById("0-s0").value = data.configLivingroom.s0;
                    document.getElementById("0-s1").value = data.configLivingroom.s1;
                    document.getElementById("0-s2").value = data.configLivingroom.s2;
                    document.getElementById("0-s3").value = data.configLivingroom.s3;
                    document.getElementById("0-s4").value = data.configLivingroom.s4;
                    document.getElementById("0-s5").value = data.configLivingroom.s5;
                    document.getElementById("0-s6").value = data.configLivingroom.s6;
                    document.getElementById("0-s7").value = data.configLivingroom.s7;
                    document.getElementById("0-s8").value = data.configLivingroom.s8;
                    document.getElementById("1-s0").value = data.configBedroom.s0;
                    document.getElementById("1-s1").value = data.configBedroom.s1;
                    document.getElementById("1-s2").value = data.configBedroom.s2;
                    document.getElementById("1-s3").value = data.configBedroom.s3;
                    document.getElementById("1-s4").value = data.configBedroom.s4;
                    document.getElementById("1-s5").value = data.configBedroom.s5;
                    document.getElementById("1-s6").value = data.configBedroom.s6;
                    document.getElementById("1-s7").value = data.configBedroom.s7;
                    document.getElementById("1-s8").value = data.configBedroom.s8;
                    document.getElementById("2-s0").value = data.configBathroom.s0;
                    document.getElementById("2-s1").value = data.configBathroom.s1;
                    document.getElementById("2-s2").value = data.configBathroom.s2;
                    document.getElementById("2-s3").value = data.configBathroom.s3;
                    document.getElementById("2-s4").value = data.configBathroom.s4;
                    document.getElementById("2-s5").value = data.configBathroom.s5;
                    document.getElementById("2-s6").value = data.configBathroom.s6;
                    document.getElementById("2-s7").value = data.configBathroom.s7;
                    document.getElementById("2-s8").value = data.configBathroom.s8;
                    document.getElementById("3-s0").value = data.configKitchen.s0;
                    document.getElementById("3-s1").value = data.configKitchen.s1;
                    document.getElementById("3-s2").value = data.configKitchen.s2;
                    document.getElementById("3-s3").value = data.configKitchen.s3;
                    document.getElementById("3-s4").value = data.configKitchen.s4;
                    document.getElementById("3-s5").value = data.configKitchen.s5;
                    document.getElementById("3-s6").value = data.configKitchen.s6;
                    document.getElementById("3-s7").value = data.configKitchen.s7;
                    document.getElementById("3-s8").value = data.configKitchen.s8;
                    document.getElementById("4-s0").value = data.configHallway.s0;
                    document.getElementById("4-s1").value = data.configHallway.s1;
                    document.getElementById("4-s2").value = data.configHallway.s2;
                    document.getElementById("4-s3").value = data.configHallway.s3;
                    document.getElementById("4-s4").value = data.configHallway.s4;
                    document.getElementById("4-s5").value = data.configHallway.s5;
                    document.getElementById("4-s6").value = data.configHallway.s6;
                    document.getElementById("4-s7").value = data.configHallway.s7;
                    document.getElementById("4-s8").value = data.configHallway.s8;
                } else {
                    console.log(`position is not currently rendered in the SPA. UI skip applied.`);
                }
            }
        )
        .catch(error => {
            console.error("Fetch error:", error);
        });
    zeroOutAll();
}

function zeroOutAll() {
    console.log("Zeroing out all presence values");
    movingGateEnergy.forEach(arr => arr.length = 0);
    stationaryGateEnergy.forEach(arr => arr.length = 0);
    for (let i = 0; i < 5; i++) {
        for (let j = 0; j < 9; j++) {
            document.getElementById(i + "-m" + j + "-max").textContent = "0";
            document.getElementById(i + "-m" + j + "-now").textContent = "0";
            document.getElementById(i + "-s" + j + "-max").textContent = "0";
            document.getElementById(i + "-s" + j + "-now").textContent = "0";
        }
    }
}

function setPresenceVariables(id) {
    stompClient.send("/app/client/presence", {}, JSON.stringify({
        'id': id,
        'values': [Number(document.getElementById(id + '-m0').value),
            Number(document.getElementById(id + '-m1').value),
            Number(document.getElementById(id + '-m2').value),
            Number(document.getElementById(id + '-m3').value),
            Number(document.getElementById(id + '-m4').value),
            Number(document.getElementById(id + '-m5').value),
            Number(document.getElementById(id + '-m6').value),
            Number(document.getElementById(id + '-m7').value),
            Number(document.getElementById(id + '-m8').value),
            Number(document.getElementById(id + '-s0').value),
            Number(document.getElementById(id + '-s1').value),
            Number(document.getElementById(id + '-s2').value),
            Number(document.getElementById(id + '-s3').value),
            Number(document.getElementById(id + '-s4').value),
            Number(document.getElementById(id + '-s5').value),
            Number(document.getElementById(id + '-s6').value),
            Number(document.getElementById(id + '-s7').value),
            Number(document.getElementById(id + '-s8').value)
        ]
    }));
}

//Camera

function showFrameRate(message) {
    document.querySelector(`#camList [data-cam="cam1"] [data-fps]`).textContent = message.fps;
    document.querySelector(`#camList [data-cam="cam1"] [data-fpm]`).textContent = message.fpm;
}


//Herb pot

function setLightSwitch(isOn) {
    const lightSw = document.getElementById('light-sw');
    const lightIndicator = document.getElementById('light-indicator');
    const lightTxt = document.getElementById('light-status-txt');
    if (!lightSw || !lightTxt || !lightIndicator) return;
    lightSw.classList.toggle('on', isOn);
}

function setLightIndicator(isOn) {
    const lightSw = document.getElementById('light-sw');
    const lightIndicator = document.getElementById('light-indicator');
    const lightTxt = document.getElementById('light-status-txt');
    if (!lightSw || !lightTxt || !lightIndicator) return;
    lightTxt.textContent = isOn ? 'Включена' : 'Изключена';
    lightIndicator.textContent = isOn ? 'ON' : 'OFF';
    lightIndicator.className = 'cp-light-indicator ' + (isOn ? 'cp-light-indicator--on' : 'cp-light-indicator--off');
}

function setWaterSwitch(isOn) {
    const waterSw = document.getElementById('water-sw');
    const waterTxt = document.getElementById('water-status-txt');
    if (!waterSw) return;
    waterSw.classList.toggle('on', isOn);
    waterTxt.textContent = isOn ? 'Активно' : 'Изключено';
}

function showPotData(message) {
    document.getElementById("temp1").textContent = (message.temp1 + "°C");
    document.getElementById("temp2").textContent = (message.temp2 + "°C");
    document.getElementById("moisture1").textContent = (message.moisture1 + "%");
    document.getElementById("moisture2").textContent = (message.moisture2 + "%");
    const startInput = document.getElementById('light-start');
    if (!startInput.value) document.getElementById('light-start').value = message.herbLightStartTime;
    const endInput = document.getElementById('light-end');
    if (!endInput.value) document.getElementById('light-end').value = message.herbLightEndTime;
    setLightSwitch(message.herbLightAuto);
    setLightIndicator(message.herbLight);
    setWaterSwitch(message.herbWaterAuto);
    const waterInput = document.getElementById('water-start');
    if (!waterInput.value) document.getElementById('water-start').value = message.herbWaterTime;
    const waterCount = document.getElementById('water-count');
    if (!waterCount.value) document.getElementById('water-count').value = message.waterCount;
    const waterDur = document.getElementById('water-dur');
    if (!waterDur.value) document.getElementById('water-dur').value = message.waterDuration;
    const waterInterval = document.getElementById('water-interval');
    if (!waterInterval.value) document.getElementById('water-interval').value = message.waterInterval;
    const waterAlert = document.getElementById('moisture-alert-threshold');
    if (!waterAlert.value) document.getElementById('moisture-alert-threshold').value = message.humAlert;
    const waterTrigger = document.getElementById('moisture-water-threshold');
    if (!waterTrigger.value) document.getElementById('moisture-water-threshold').value = message.humTrigger;
}


function water() {
    stompClient.send("/app/client/herbPot", {}, JSON.stringify({'command': 3}));
}

function herbLight() {
    stompClient.send("/app/client/herbPot", {}, JSON.stringify({'command': 4}));
}

function readTimes() {
    const start = document.getElementById("light-start").value;
    const end = document.getElementById("light-end").value;
    stompClient.send("/app/client/herbPot", {}, JSON.stringify({
        'command': 5,
        'herbLightStartTime': start,
        'herbLightEndTime': end
    }));
    console.log(start); // e.g. "22:00"
    console.log(end);   // e.g. "02:00"
}

function readWaters() {
    const start = document.getElementById("water-start").value;
    const count = document.getElementById("water-count").value;
    const dur = document.getElementById("water-dur").value;
    const interval = document.getElementById("water-interval").value;
    const alert = document.getElementById("moisture-alert-threshold").value;
    const trigger = document.getElementById("moisture-water-threshold").value;
    stompClient.send("/app/client/herbPot", {}, JSON.stringify({
        'command': 6,
        'herbWaterTime': start,
        'waterCount': count,
        'waterDuration': dur,
        'waterInterval': interval,
        'humAlert': alert,
        'humTrigger': trigger
    }));
}


//devices reboot

/* ══════════════════════════════════════════════════
       DEVICES  — add/remove objects freely
    ══════════════════════════════════════════════════ */
const DEVICES = [
    {name: 'lightSwitch', sub: 'lightSwitch', on: false},
    {name: 'doorman', sub: 'doorman', on: false},
    {name: 'kitchenStrip', sub: 'kitchenStrip', on: false},
    {name: 'kitchen2', sub: 'kitchen2', on: false},
    {name: 'bathroomStrip', sub: 'bathroomStrip', on: false},
    {name: 'bathroomFan', sub: 'bathroomFan', on: false},
    {name: 'herbPot', sub: 'herbPot', on: false},
    {name: 'lightDimmer', sub: 'lightDimmer', on: false},
    {name: 'doorlock', sub: 'doorlock', on: false},
    {name: 'presence', sub: 'presence', on: false},
    {name: 'lightSensor', sub: 'lightSensor', on: false},
];


function setDeviceMonitoringStatus(name, isOnline) {
    const dev = DEVICES.find(d => d.name === name);
    if (!dev?.sw) return;
    dev.sw.classList.toggle('on', isOnline);
}

function getDeviceStatuses() {
    fetch('/reboot/monitoring')  // your backend endpoint
        .then(response => {
            if (!response.ok) {
                throw new Error("Network response was not ok");
            }
            return response.json(); // parse JSON
        })
        .then(data => {
                console.log("Received device statuses:", data);

                // Example: iterate over key-value pairs
                Object.entries(data).forEach(([device, status]) => {
                    console.log(`Device: ${device}, Status: ${status}`);
                    setDeviceMonitoringStatus(device, status);
                });
            }
        )
        .catch(error => {
            console.error("Fetch error:", error);
        });
}


function setDeviceStatus(name, isOnline) {
    const dev = DEVICES.find(d => d.name === name);
    if (!dev?.dot) return;
    dev.dot.classList.toggle('online', isOnline);
    dev.dot.classList.toggle('offline', !isOnline);
}

function showState(message) {
    for (const [key, value] of Object.entries(message)) {
        setDeviceStatus(key, value);
    }
}


function toggleRebootMonitoring(device, monitor) {
    console.log(device, monitor);
    fetch(`/reboot/monitoring/${device}`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify(monitor)
    })
        .then(response => {
            if (!response.ok) {
                console.error("Request failed");
            }
        });
}

function rebootDevice(device) {
    console.log("Rebooting device:", device);
    fetch(`/reboot/rebooting/${device}`, {
        method: 'POST'
    })
        .then(response => {
            if (!response.ok) {
                console.error("Request failed");
            }
        });
}