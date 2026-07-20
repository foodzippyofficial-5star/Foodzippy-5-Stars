<?php
include 'include/main_header.php';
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
                <div><h4>Support Chat (Realtime)</h4><p>Chat with users and vendors</p></div>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                            <div class="row">
                                <div class="col-md-4" style="border-right:1px solid #eee;">
                                    <div class="d-flex align-items-center justify-content-between mb-2">
                                        <h5 style="margin:0;">Conversations</h5>
                                        <button id="refresh-chat-list" class="btn-fz-primary btn-sm" type="button">Refresh</button>
                                    </div>
                                    <div id="chat-list" style="max-height:520px; overflow-y:auto;"></div>
                                </div>

                                <div class="col-md-8">
                                    <div id="chat-header" class="mb-2 text-muted">Select a chat from the left panel.</div>
                                    <div id="chat-window" style="height:460px; overflow-y:auto; background:#f9fafc; border:1px solid #e5e5e5; border-radius:8px; padding:12px;"></div>

                                    <form id="chat-form" class="mt-2">
                                        <div class="input-group">
                                            <input id="chat-input" type="text" class="fz-form-control" placeholder="Type your reply to user/vendor/delivery..." autocomplete="off" />
                                            <div class="input-group-append">
                                                <button class="btn-fz-primary" type="submit">Send</button>
                                            </div>
                                        </div>
                                    </form>

                                    <small id="socket-status" class="text-muted d-block mt-2">Socket: connecting...</small>
                                </div>
                            </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>

    <script>
    (function () {
        var socket = null;
        var socketReady = false;
        var authPayload = null;
        var selectedChatId = '';
        var selectedChatName = '';
        var reconnectTimer = null;
        var heartbeatTimer = null;

        function esc(str) {
            return (str || '').replace(/[&<>'\"]/g, function (ch) {
                return {'&':'&amp;','<':'&lt;','>':'&gt;',"'":'&#039;','\"':'&quot;'}[ch] || ch;
            });
        }

        function setSocketStatus(text) {
            $('#socket-status').text('Socket: ' + text);
        }

        function appendMessage(msg) {
            var mine = (msg.sender_type === 'admin');
            var side = mine ? 'right' : 'left';
            var bg = mine ? '#ffe8c8' : '#ffffff';
            var align = mine ? 'text-right' : 'text-left';
            var sender = mine ? 'Admin' : (msg.sender_type + ' #' + msg.sender_id);

            var html = '' +
                '<div class="mb-2 ' + align + '">' +
                '  <div style="display:inline-block; max-width:80%; background:' + bg + '; border:1px solid #eee; border-radius:10px; padding:8px 10px;">' +
                '    <div style="font-size:11px; color:#666; margin-bottom:2px;">' + esc(sender) + '</div>' +
                '    <div style="font-size:14px; color:#222; word-break:break-word;">' + esc(msg.message || '') + '</div>' +
                '    <div style="font-size:10px; color:#888; margin-top:4px;">' + esc(msg.timestamp || '') + '</div>' +
                '  </div>' +
                '</div>';

            $('#chat-window').append(html);
            $('#chat-window').scrollTop($('#chat-window')[0].scrollHeight);
        }

        function renderChatList(chats) {
            var html = '';
            if (!Array.isArray(chats) || chats.length === 0) {
                html = '<div class="text-muted">No chats yet.</div>';
                $('#chat-list').html(html);
                return;
            }

            chats.forEach(function (chat) {
                var activeCls = (selectedChatId === chat.chat_id) ? 'background:#fff7eb; border-color:#ffd59d;' : '';
                var unread = parseInt(chat.unread_for_admin || 0, 10);
                var unreadHtml = unread > 0
                    ? '<span class="badge badge-danger" style="float:right;">' + unread + '</span>'
                    : '';

                var label = (chat.actor_name || (chat.actor_type + ' #' + chat.actor_id)) + ' (' + (chat.actor_type || '') + ')';

                html += '' +
                    '<div class="chat-list-item" data-chat-id="' + esc(chat.chat_id) + '" data-chat-name="' + esc(label) + '" ' +
                    'style="padding:10px; border:1px solid #eee; border-radius:8px; margin-bottom:8px; cursor:pointer; ' + activeCls + '">' +
                    unreadHtml +
                    '<div style="font-weight:600; color:#222;">' + esc(label) + '</div>' +
                    '<div style="font-size:12px; color:#666; margin-top:2px;">' + esc(chat.last_message || '') + '</div>' +
                    '<div style="font-size:11px; color:#999; margin-top:2px;">' + esc(chat.last_message_at || '') + '</div>' +
                    '</div>';
            });

            $('#chat-list').html(html);
        }

        function loadChatList() {
            $.getJSON('admin_chat_list.php', function (resp) {
                if (resp && resp.Result === 'true') {
                    renderChatList(resp.chats || []);
                }
            });
        }

        function joinSelectedChat() {
            if (!socketReady || !selectedChatId || !authPayload) {
                return;
            }

            socket.send(JSON.stringify({
                type: 'chat_join',
                chat_id: selectedChatId
            }));
        }

        function loadHistory(chatId) {
            $('#chat-window').html('');

            $.getJSON('admin_chat_history.php', { chat_id: chatId, limit: 200 }, function (resp) {
                if (!resp || resp.Result !== 'true') {
                    return;
                }

                (resp.messages || []).forEach(function (m) {
                    appendMessage(m);
                });
            });
        }

        function selectChat(chatId, chatName) {
            selectedChatId = chatId;
            selectedChatName = chatName;
            $('#chat-header').text('Chat: ' + chatName + ' | ' + chatId);
            loadHistory(chatId);
            loadChatList();
            joinSelectedChat();
        }

        function connectSocket() {
            $.getJSON('admin_chat_ws_token.php', function (authResp) {
                if (!authResp || authResp.Result !== 'true' || !authResp.chat || !authResp.chat.socket_token || !authResp.ws_url) {
                    setSocketStatus('auth failed');
                    return;
                }

                authPayload = {
                    type: 'auth',
                    sender_type: authResp.chat.sender_type,
                    sender_id: authResp.chat.sender_id,
                    token: authResp.chat.socket_token
                };

                socket = new WebSocket(authResp.ws_url);
                setSocketStatus('connecting');

                socket.onopen = function () {
                    socketReady = true;
                    setSocketStatus('connected');
                    socket.send(JSON.stringify(authPayload));
                    if (selectedChatId) {
                        joinSelectedChat();
                    }
                    // Heartbeat — keeps connection alive through proxy
                    if (heartbeatTimer) clearInterval(heartbeatTimer);
                    heartbeatTimer = setInterval(function () {
                        if (socket && socket.readyState === 1) {
                            socket.send(JSON.stringify({ type: 'ping' }));
                        }
                    }, 20000);
                };

                socket.onmessage = function (evt) {
                    try {
                        var data = JSON.parse(evt.data || '{}');

                        if (data.type === 'auth_ok') {
                            setSocketStatus('authenticated');
                            if (selectedChatId) {
                                joinSelectedChat();
                            }
                            return;
                        }

                        if (data.type === 'chat') {
                            if (data.chat_id === selectedChatId) {
                                appendMessage(data);
                            }
                            loadChatList();
                            return;
                        }
                    } catch (e) {
                        // Ignore malformed realtime payloads.
                    }
                };

                socket.onclose = function () {
                    socketReady = false;
                    if (heartbeatTimer) { clearInterval(heartbeatTimer); heartbeatTimer = null; }
                    setSocketStatus('disconnected, retrying...');
                    if (reconnectTimer) clearTimeout(reconnectTimer);
                    reconnectTimer = setTimeout(connectSocket, 3000);
                };

                socket.onerror = function () {
                    setSocketStatus('error');
                };
            });
        }

        $('#refresh-chat-list').on('click', function () {
            loadChatList();
        });

        $(document).on('click', '.chat-list-item', function () {
            var chatId = $(this).data('chat-id') || '';
            var chatName = $(this).data('chat-name') || '';
            if (!chatId) {
                return;
            }
            selectChat(chatId, chatName);
        });

        $('#chat-form').on('submit', function (e) {
            e.preventDefault();

            var message = ($('#chat-input').val() || '').trim();
            if (!message || !selectedChatId) {
                return;
            }

            if (!socket || !socketReady || socket.readyState !== 1 || !authPayload) {
                toastr.error('Socket is not connected yet. Please wait a moment.', 'Support Chat');
                return;
            }

            var payload = {
                type: 'chat',
                chat_id: selectedChatId,
                sender_id: authPayload.sender_id,
                sender_type: authPayload.sender_type,
                message: message,
                timestamp: new Date().toISOString()
            };

            socket.send(JSON.stringify(payload));
            $('#chat-input').val('');
        });

        loadChatList();
        connectSocket();
        setInterval(loadChatList, 10000);
    })();
    </script>
</body>
</html>
