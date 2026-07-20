<div id="preloader">
        <div class="sk-three-bounce">
            <div class="sk-child sk-bounce1"></div>
            <div class="sk-child sk-bounce2"></div>
            <div class="sk-child sk-bounce3"></div>
        </div>
    </div>

    <style>
        .nav-header .brand-logo {
            display: flex;
            align-items: center;
            gap: 12px;
        }

        .nav-header .brand-logo .brand-logo-wrap {
            width: 50px;
            height: 50px;
            border-radius: 8px;
            overflow: hidden;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            flex: 0 0 50px;
            background: #7367F0;
            font-size: 18px;
            font-weight: 700;
            color: #fff;
        }

        .nav-header .brand-logo .brand-logo-img {
            display: none;
        }

        .nav-header .brand-logo .brand-logo-wrap::before {
            content: "FZ";
        }

        .nav-header .brand-logo .brand-title {
            line-height: 1;
        }
    </style>
   
    <div id="main-wrapper">

        <!--**********************************
            Nav header start
        ***********************************-->
        <div class="nav-header">
            <a href="javascript:void(0);" class="brand-logo">
                <span class="brand-logo-wrap">
                    <img src="<?php echo $set['weblogo'];?>" alt="<?php echo htmlspecialchars($set['webname']); ?> logo" class="brand-logo-img"/>
                </span>
				<div class="brand-title"><?php echo $set['webname'];?></div>
            </a>
            <div class="nav-control">
                <div class="hamburger">
                    <span class="line"></span><span class="line"></span><span class="line"></span>
                </div>
            </div>
        </div>