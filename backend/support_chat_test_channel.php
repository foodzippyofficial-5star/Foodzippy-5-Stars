<?php
include 'include/main_header.php';
require_once dirname(__FILE__) . '/include/chat_ws_config.php';

$defaultWsUrl = defined('WS_URL') ? WS_URL : 'ws://192.168.1.59:8081';
if ($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>
    .loader-wrapper { display: none; }
    </style>
    <?php
    exit('You are not authorized');
}
?>
<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="fz-page-header">
                <div><h4>WebSocket Test Channel</h4><p>Test real-time chat connection</p></div>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                            <div class="alert alert-info" role="alert">
                                Use this page to test WebSocket connection and realtime chat payloads from browser.
                                Open the same page in two tabs, join the same chat_id, and send messages to verify broadcast.
                            </div>

                            <div class="row">
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label>WebSocket URL</label>
                                        <input id="ws_url" type="text" class="fz-form-control" value="<?php echo htmlspecialchars($defaultWsUrl, ENT_QUOTES, 'UTF-8'); ?>" placeholder="ws://192.168.1.59:8081" />
                                        <small class="text-muted">Must be client-reachable URL, not 0.0.0.0/localhost.</small>
                                    </div>
                                </div>
                                <div class="col-md-6 d-flex align-items-end">
                                    <div class="form-group w-100">
                                        <button id="btn_load_admin_token" type="button" class="btn btn-primary mr-2">Load Admin Token</button>
                                        <button id="btn_connect" type="button" class="btn btn-success mr-2">Connect</button>
                                        <button id="btn_disconnect" type="button" class="btn-fz-danger">Disconnect</button>
                                    </div>
                                </div>
                            </div>

                            <div class="row">
                                <div class="col-md-3">
                                    <div class="form-group">
                                        <label>Sender Type</label>
                                        <input id="sender_type" type="text" class="fz-form-control" value="admin" />
                                    </div>
                                </div>
                                <div class="col-md-3">
                                    <div class="form-group">
                                        <label>Sender ID</label>
                                        <input id="sender_id" type="text" class="fz-form-control" placeholder="1" />
                                    </div>
                                </div>
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label>Socket Token</label>
                                        <input id="socket_token" type="text" class="fz-form-control" placeholder="short-lived token" />
                                    </div>
                                </div>
                            </div>

                            <div class="row">
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label>chat_id</label>
                                        <input id="chat_id" type="text" class="fz-form-control" value="user_123" />
                                        <small class="text-muted">Examples: user_123, vendor_45, delivery_78</small>
                                    </div>
                                </div>
                                <div class="col-md-6 d-flex align-items-end">
                                    <div class="form-group w-100">
                                        <button id="btn_auth" type="button" class="btn btn-warning mr-2">Send Auth</button>
                                        <button id="btn_join" type="button" class="btn-fz-info">Join Channel</button>
                                    </div>
                                </div>
                            </div>

                            <div class="row">
                                <div class="col-md-10">
                                    <div class="form-group">
                                        <label>Message</label>
                                        <input id="message_text" type="text" class="fz-form-control" placeholder="Type test message" />
                                    </div>
                                </div>
                                <div class="col-md-2 d-flex align-items-end">
                                    <div class="form-group w-100">
                                        <button id="btn_send" type="button" class="btn-fz-dark btn-block">Send Chat</button>
                                    </div>
                                </div>
                            </div>

                            <div class="row">
                                <div class="col-md-12">
                                    <div class="d-flex align-items-center justify-content-between">
                                        <h5 style="margin:0;">Socket Logs</h5>
                                        <small id="socket_state" class="text-muted">State: Disconnected</small>
                                    </div>
                                    <pre id="socket_logs" style="height:320px; overflow:auto; background:#0d1117; color:#c9d1d9; border-radius:8px; padding:10px; margin-top:10px;"></pre>
                                </div>
                            </div>

                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>

    <script>
    (function () {
        const WS_URL = <?php echo json_encode($defaultWsUrl); ?>;
        var ws = null;

        function nowTime() {
            return new Date().toLocaleTimeString();
        }

        function addLog(type, data) {
            var logs = document.getElementById('socket_logs');
            var line = '[' + nowTime() + '] [' + type + '] ' + (typeof data === 'string' ? data : JSON.stringify(data));
            logs.textContent += line + '\n';
            logs.scrollTop = logs.scrollHeight;
        }

        function setState(text) {
            document.getElementById('socket_state').textContent = 'State: ' + text;
        }

        function getVal(id) {
            return (document.getElementById(id).value || '').trim();
        }

        function sendPayload(payload) {
            if (!ws || ws.readyState !== 1) {
                toastr.error('WebSocket is not connected.', 'Test Channel');
                return;
            }
            ws.send(JSON.stringify(payload));
            addLog('OUT', payload);
        }

        document.getElementById('btn_load_admin_token').addEventListener('click', function () {
            fetch('admin_chat_ws_token.php', { method: 'GET' })
                .then(function (r) { return r.json(); })
                .then(function (data) {
                    if (!data || data.Result !== 'true') {
                        toastr.error((data && data.ResponseMsg) ? data.ResponseMsg : 'Token API failed', 'Test Channel');
                        addLog('ERROR', data || 'admin token api failed');
                        return;
                    }

                    var wsInput = document.getElementById('ws_url');
                    if (data.ws_url) {
                        wsInput.value = data.ws_url;
                    }
                    document.getElementById('sender_type').value = (data.chat && data.chat.sender_type) ? data.chat.sender_type : 'admin';
                    document.getElementById('sender_id').value = (data.chat && data.chat.sender_id) ? data.chat.sender_id : '';
                    document.getElementById('socket_token').value = (data.chat && data.chat.socket_token) ? data.chat.socket_token : '';

                    if (data.WarningMsg) {
                        addLog('WARN', data.WarningMsg);
                        toastr.warning(data.WarningMsg, 'Test Channel');
                    }

                    addLog('INFO', 'Admin token loaded');
                    toastr.success('Admin token loaded', 'Test Channel');
                })
                .catch(function (e) {
                    addLog('ERROR', e.message || 'fetch error');
                    toastr.error('Failed to load admin token', 'Test Channel');
                });
        });

        document.getElementById('btn_connect').addEventListener('click', function () {
            var url = getVal('ws_url');
            if (!url) {
                toastr.error('Please enter WebSocket URL.', 'Test Channel');
                return;
            }

            try {
                ws = new WebSocket(url);
                setState('Connecting');
                addLog('INFO', 'Connecting to ' + url);

                ws.onopen = function () {
                    setState('Connected');
                    addLog('INFO', 'Connected');
                };

                ws.onmessage = function (evt) {
                    var text = evt.data || '';
                    try {
                        addLog('IN', JSON.parse(text));
                    } catch (e) {
                        addLog('IN', text);
                    }
                };

                ws.onerror = function (evt) {
                    setState('Error');
                    addLog('ERROR', 'Socket error');
                };

                ws.onclose = function () {
                    setState('Disconnected');
                    addLog('INFO', 'Disconnected');
                };
            } catch (e) {
                addLog('ERROR', e.message || 'Connection failed');
                toastr.error('WebSocket connection failed', 'Test Channel');
            }
        });

        document.getElementById('btn_disconnect').addEventListener('click', function () {
            if (ws) {
                ws.close(1000, 'manual_close');
                ws = null;
            }
        });

        document.getElementById('btn_auth').addEventListener('click', function () {
            sendPayload({
                type: 'auth',
                sender_type: getVal('sender_type'),
                sender_id: getVal('sender_id'),
                token: getVal('socket_token')
            });
        });

        document.getElementById('btn_join').addEventListener('click', function () {
            sendPayload({
                type: 'chat_join',
                chat_id: getVal('chat_id')
            });
        });

        document.getElementById('btn_send').addEventListener('click', function () {
            var message = getVal('message_text');
            if (!message) {
                return;
            }
            sendPayload({
                type: 'chat',
                chat_id: getVal('chat_id'),
                sender_id: getVal('sender_id'),
                sender_type: getVal('sender_type'),
                message: message,
                timestamp: new Date().toISOString()
            });
            document.getElementById('message_text').value = '';
        });
    })();
    </script>
</body>
</html>
