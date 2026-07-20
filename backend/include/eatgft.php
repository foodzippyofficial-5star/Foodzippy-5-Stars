<!-- Required vendors -->
<script src="vendor/javam/javam.js"></script>
<script src="vendor/sanket/js/sanket.min.js"></script>
<script src="vendor/sanhubai/dist/js/eatggy-select.min.js"></script>

<!-- Chart peity plugin -->
<script src="vendor/peity/jquery.peity.min.js"></script>

<!-- Toastr -->
<script src="vendor/manuram/js/manuram.js"></script>

<!-- Theme js -->
<script src="js/eat.min.js"></script>

<!-- Loader Hide on Page Load -->
<script type="text/javascript">
// Hide loader immediately
(function() {
    function hideLoader() {
        var loader = document.querySelector('.loader-wrapper');
        if(loader) {
            loader.style.display = 'none !important';
            loader.style.visibility = 'hidden !important';
            if(loader.parentNode) {
                loader.parentNode.removeChild(loader);
            }
        }
        // Show main content
        var body = document.querySelector('body');
        if(body) {
            body.style.visibility = 'visible';
            body.style.opacity = '1';
        }
    }

    // Hide loader on DOM ready
    if(document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', hideLoader);
    } else {
        hideLoader();
    }

    // Hide loader on window load
    window.addEventListener('load', hideLoader);

    // Force hide after 1 second
    setTimeout(hideLoader, 1000);

    // Emergency hide after 3 seconds
    setTimeout(hideLoader, 3000);
})();
</script>
